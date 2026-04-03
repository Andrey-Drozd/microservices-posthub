package com.posthub.postservice.service.impl;

import com.posthub.postservice.integration.iam.IamServiceClient;
import com.posthub.postservice.kafka.KafkaMessageService;
import com.posthub.postservice.mapper.PostMapper;
import com.posthub.postservice.model.dto.post.PostDTO;
import com.posthub.postservice.model.entity.Post;
import com.posthub.postservice.model.exception.DataExistException;
import com.posthub.postservice.model.exception.NotFoundException;
import com.posthub.postservice.model.request.post.PostRequest;
import com.posthub.postservice.model.request.post.UpdatePostRequest;
import com.posthub.postservice.model.response.IamResponse;
import com.posthub.postservice.repository.PostRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PostServiceImplTest {

    @Mock
    private PostRepository postRepository;

    @Mock
    private PostMapper postMapper;

    @Mock
    private IamServiceClient iamServiceClient;

    @Mock
    private KafkaMessageService kafkaMessageService;

    @InjectMocks
    private PostServiceImpl postService;

    private Post existingPost;
    private PostDTO existingPostDto;

    @BeforeEach
    void setUp() {

        existingPost = new Post();
        existingPost.setId(10);
        existingPost.setTitle("Hello");
        existingPost.setContent("World");
        existingPost.setLikes(0);
        existingPost.setAuthorUserId(1);
        existingPost.setCreatedBy("testUser");
        existingPost.setDeleted(false);

        LocalDateTime created = LocalDateTime.now().minusDays(1);
        existingPost.setCreated(created);
        existingPost.setUpdated(created);

        existingPostDto = PostDTO.builder()
                .id(existingPost.getId())
                .title(existingPost.getTitle())
                .content(existingPost.getContent())
                .likes(existingPost.getLikes())
                .created(existingPost.getCreated())
                .createdBy(existingPost.getCreatedBy())
                .build();
    }

    @Test
    @DisplayName("getById: когда пост существует — возвращаем IamResponse с PostDTO")
    void getById_whenPostExists_returnsIamResponseWithPostDTO() {

        when(postRepository.findByIdAndDeletedFalse(10)).thenReturn(Optional.of(existingPost));
        when(postMapper.toPostDTO(existingPost)).thenReturn(existingPostDto);

        IamResponse<PostDTO> response = postService.getById(10);

        assertThat(response).isNotNull();
        assertThat(response.getPayload()).isEqualTo(existingPostDto);

        verify(postRepository).findByIdAndDeletedFalse(10);
        verify(postMapper).toPostDTO(existingPost);
    }

    @Test
    @DisplayName("getById: когда пост не найден — бросаем NotFoundException и не трогаем mapper")
    void getById_whenPostNotFound_throwsNotFoundException() {

        when(postRepository.findByIdAndDeletedFalse(999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> postService.getById(999))
                .isInstanceOf(NotFoundException.class);

        verify(postRepository).findByIdAndDeletedFalse(999);
        verify(postMapper, never()).toPostDTO(any());
    }

    @Test
    @DisplayName("createPost: создаёт пост, сохраняет и возвращает DTO")
    void createPost_whenTitleUniqueAndUserExists_createsAndReturnsDto() {

        PostRequest request = new PostRequest("New title", "New content", 0);

        when(postRepository.existsByTitle(request.getTitle())).thenReturn(false);
        when(iamServiceClient.getUsernameById(1)).thenReturn(Optional.of("testUser"));

        Post newPostEntity = new Post();
        newPostEntity.setTitle(request.getTitle());
        newPostEntity.setContent(request.getContent());
        newPostEntity.setLikes(request.getLikes());
        newPostEntity.setAuthorUserId(1);
        newPostEntity.setCreatedBy("testUser");
        when(postMapper.createPost(1, "testUser", request)).thenReturn(newPostEntity);

        Post savedPost = new Post();
        savedPost.setId(100);
        savedPost.setTitle(newPostEntity.getTitle());
        savedPost.setContent(newPostEntity.getContent());
        savedPost.setLikes(newPostEntity.getLikes());
        savedPost.setAuthorUserId(1);
        savedPost.setCreatedBy("testUser");
        when(postRepository.save(newPostEntity)).thenReturn(savedPost);

        PostDTO savedDto = PostDTO.builder()
                .id(savedPost.getId())
                .title(savedPost.getTitle())
                .content(savedPost.getContent())
                .likes(savedPost.getLikes())
                .created(savedPost.getCreated())
                .createdBy(savedPost.getCreatedBy())
                .build();
        when(postMapper.toPostDTO(savedPost)).thenReturn(savedDto);

        IamResponse<PostDTO> response = postService.createPost(1, request);

        assertThat(response).isNotNull();
        assertThat(response.getPayload()).isEqualTo(savedDto);

        verify(postRepository).existsByTitle(request.getTitle());
        verify(iamServiceClient).getUsernameById(1);
        verify(postMapper).createPost(1, "testUser", request);
        verify(postRepository).save(newPostEntity);
        verify(kafkaMessageService).sendPostCreatedMessage(1, 100);
        verify(postMapper).toPostDTO(savedPost);
    }

    @Test
    @DisplayName("createPost: если title уже существует — бросаем DataExistException и не сохраняем")
    void createPost_whenTitleExists_throwsDataExistException() {

        PostRequest request = new PostRequest("Duplicate", "content", 0);
        when(postRepository.existsByTitle(request.getTitle())).thenReturn(true);

        assertThatThrownBy(() -> postService.createPost(1, request))
                .isInstanceOf(DataExistException.class);

        verify(postRepository).existsByTitle(request.getTitle());
        verify(iamServiceClient, never()).getUsernameById(any());
        verify(postRepository, never()).save(any());
        verify(postMapper, never()).createPost(any(), any(), any());
    }

    @Test
    @DisplayName("updatePost: обновляет пост, проставляет updated и сохраняет")
    void updatePost_whenPostExists_updatesAndSaves() {

        LocalDateTime originalCreated = existingPost.getCreated();

        UpdatePostRequest request = new UpdatePostRequest("Updated title", "Updated content", 10);

        when(postRepository.findByIdAndDeletedFalse(10)).thenReturn(Optional.of(existingPost));
        when(postRepository.save(any(Post.class))).thenAnswer(invocation -> invocation.getArgument(0, Post.class));
        when(postMapper.toPostDTO(any(Post.class))).thenReturn(existingPostDto);

        IamResponse<PostDTO> response = postService.updatePost(10, request);

        assertThat(response).isNotNull();
        assertThat(response.getPayload()).isEqualTo(existingPostDto);

        verify(postMapper).updatePost(existingPost, request);

        ArgumentCaptor<Post> postCaptor = ArgumentCaptor.forClass(Post.class);
        verify(postRepository).save(postCaptor.capture());

        Post savedPost = postCaptor.getValue();
        assertThat(savedPost.getUpdated()).isNotNull();
        assertThat(savedPost.getUpdated()).isAfter(originalCreated);
    }

    @Test
    @DisplayName("updatePost: если пост не найден — бросаем NotFoundException и не вызываем update/save")
    void updatePost_whenPostNotFound_throwsNotFoundException() {

        when(postRepository.findByIdAndDeletedFalse(999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> postService.updatePost(999, new UpdatePostRequest("t", "c", 0)))
                .isInstanceOf(NotFoundException.class);

        verify(postMapper, never()).updatePost(any(), any());
        verify(postRepository, never()).save(any());
    }

    @Test
    @DisplayName("softDeletePost: помечает пост удалённым (deleted=true) и сохраняет")
    void softDeletePost_marksDeletedAndSaves() {

        when(postRepository.findByIdAndDeletedFalse(10)).thenReturn(Optional.of(existingPost));
        when(postRepository.save(any(Post.class))).thenAnswer(invocation -> invocation.getArgument(0, Post.class));

        postService.softDeletePost(10);

        ArgumentCaptor<Post> postCaptor = ArgumentCaptor.forClass(Post.class);
        verify(postRepository).save(postCaptor.capture());

        Post savedPost = postCaptor.getValue();
        assertThat(savedPost.getDeleted()).isTrue();
    }

    @Test
    @DisplayName("softDeletePost: если пост не найден — бросаем NotFoundException и не вызываем save")
    void softDeletePost_whenPostNotFound_throwsNotFoundException() {

        when(postRepository.findByIdAndDeletedFalse(999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> postService.softDeletePost(999))
                .isInstanceOf(NotFoundException.class);

        verify(postRepository, never()).save(any());
    }
}
