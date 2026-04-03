package com.posthub.commentservice.service.impl;

import com.posthub.commentservice.integration.iam.IamServiceClient;
import com.posthub.commentservice.integration.post.PostServiceClient;
import com.posthub.commentservice.kafka.KafkaMessageService;
import com.posthub.commentservice.mapper.CommentMapper;
import com.posthub.commentservice.model.dto.comment.CommentDTO;
import com.posthub.commentservice.model.dto.post.PostOwnerDTO;
import com.posthub.commentservice.model.entity.Comment;
import com.posthub.commentservice.model.exception.NotFoundException;
import com.posthub.commentservice.model.request.comment.CommentRequest;
import com.posthub.commentservice.model.response.IamResponse;
import com.posthub.commentservice.repository.CommentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
class CommentServiceImplTest {

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private CommentMapper commentMapper;

    @Mock
    private IamServiceClient iamServiceClient;

    @Mock
    private PostServiceClient postServiceClient;

    @Mock
    private KafkaMessageService kafkaMessageService;

    @InjectMocks
    private CommentServiceImpl commentService;

    private Comment existingComment;
    private PostOwnerDTO owner;
    private CommentDTO existingCommentDto;

    @BeforeEach
    void setUp() {
        owner = PostOwnerDTO.builder()
                .id(1)
                .username("testUser")
                .build();

        existingComment = new Comment();
        existingComment.setId(10);
        existingComment.setPostId(100);
        existingComment.setAuthorUserId(1);
        existingComment.setMessage("Hello!");
        existingComment.setCreated(LocalDateTime.now().minusDays(1));
        existingComment.setUpdated(existingComment.getCreated());
        existingComment.setDeleted(false);
        existingComment.setCreatedBy(owner.username());

        existingCommentDto = CommentDTO.builder()
                .id(existingComment.getId())
                .postId(existingComment.getPostId())
                .owner(owner)
                .message(existingComment.getMessage())
                .created(existingComment.getCreated())
                .updated(existingComment.getUpdated())
                .build();
    }

    @Test
    @DisplayName("getById: когда комментарий существует — возвращаем IamResponse с CommentDTO")
    void getById_whenCommentExists_returnsIamResponseWithCommentDTO() {

        when(commentRepository.findByIdAndDeletedFalse(10)).thenReturn(Optional.of(existingComment));
        when(iamServiceClient.getOwnerById(1)).thenReturn(Optional.of(owner));
        when(commentMapper.toCommentDTO(existingComment, owner)).thenReturn(existingCommentDto);

        IamResponse<CommentDTO> response = commentService.getById(10);

        assertThat(response).isNotNull();
        assertThat(response.getPayload()).isEqualTo(existingCommentDto);

        verify(commentRepository).findByIdAndDeletedFalse(10);
        verify(iamServiceClient).getOwnerById(1);
        verify(commentMapper).toCommentDTO(existingComment, owner);
    }

    @Test
    @DisplayName("getById: когда комментарий не найден — бросаем NotFoundException и не трогаем mapper")
    void getById_whenCommentNotFound_throwsNotFoundException() {

        when(commentRepository.findByIdAndDeletedFalse(999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> commentService.getById(999))
                .isInstanceOf(NotFoundException.class);

        verify(commentRepository).findByIdAndDeletedFalse(999);
        verify(iamServiceClient, never()).getOwnerById(any());
        verify(commentMapper, never()).toCommentDTO(any(), any());
    }

    @Test
    @DisplayName("createComment: создаёт комментарий, сохраняет и возвращает DTO")
    void createComment_whenUserExistsAndPostExists_createsAndReturnsDto() {

        CommentRequest request = new CommentRequest();
        request.setPostId(100);
        request.setMessage("New comment");

        when(iamServiceClient.getOwnerById(1)).thenReturn(Optional.of(owner));
        when(postServiceClient.existsById(100)).thenReturn(true);

        Comment newComment = new Comment();
        newComment.setPostId(100);
        newComment.setAuthorUserId(1);
        newComment.setMessage("New comment");
        newComment.setCreatedBy(owner.username());
        when(commentMapper.createComment(1, owner.username(), request)).thenReturn(newComment);

        Comment saved = new Comment();
        saved.setId(55);
        saved.setPostId(100);
        saved.setAuthorUserId(1);
        saved.setMessage("New comment");
        saved.setCreatedBy(owner.username());
        when(commentRepository.save(newComment)).thenReturn(saved);

        CommentDTO savedDto = CommentDTO.builder()
                .id(55)
                .postId(100)
                .owner(owner)
                .message("New comment")
                .created(saved.getCreated())
                .updated(saved.getUpdated())
                .build();
        when(commentMapper.toCommentDTO(saved, owner)).thenReturn(savedDto);

        IamResponse<CommentDTO> response = commentService.createComment(1, request);

        assertThat(response).isNotNull();
        assertThat(response.getPayload()).isEqualTo(savedDto);

        verify(iamServiceClient).getOwnerById(1);
        verify(postServiceClient).existsById(100);
        verify(commentMapper).createComment(1, owner.username(), request);
        verify(commentRepository).save(newComment);
        verify(kafkaMessageService).sendCommentCreatedMessage(1, 55);
        verify(commentMapper).toCommentDTO(saved, owner);
    }

    @Test
    @DisplayName("createComment: если пользователь не найден — бросаем NotFoundException и не создаём комментарий")
    void createComment_whenUserNotFound_throwsNotFoundException() {

        CommentRequest request = new CommentRequest();
        request.setPostId(100);
        request.setMessage("New comment");

        when(iamServiceClient.getOwnerById(1)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> commentService.createComment(1, request))
                .isInstanceOf(NotFoundException.class);

        verify(iamServiceClient).getOwnerById(1);
        verify(postServiceClient, never()).existsById(any());
        verify(commentMapper, never()).createComment(any(), any(), any());
        verify(commentRepository, never()).save(any());
        verify(kafkaMessageService, never()).sendCommentCreatedMessage(any(), any());
    }

    @Test
    @DisplayName("createComment: если пост не найден — бросаем NotFoundException и не создаём комментарий")
    void createComment_whenPostNotFound_throwsNotFoundException() {

        CommentRequest request = new CommentRequest();
        request.setPostId(999);
        request.setMessage("New comment");

        when(iamServiceClient.getOwnerById(1)).thenReturn(Optional.of(owner));
        when(postServiceClient.existsById(999)).thenReturn(false);

        assertThatThrownBy(() -> commentService.createComment(1, request))
                .isInstanceOf(NotFoundException.class);

        verify(iamServiceClient).getOwnerById(1);
        verify(postServiceClient).existsById(999);
        verify(commentMapper, never()).createComment(any(), any(), any());
        verify(commentRepository, never()).save(any());
        verify(kafkaMessageService, never()).sendCommentCreatedMessage(any(), any());
    }
}
