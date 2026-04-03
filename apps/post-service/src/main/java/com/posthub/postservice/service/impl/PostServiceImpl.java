package com.posthub.postservice.service.impl;

import com.posthub.postservice.integration.iam.IamServiceClient;
import com.posthub.postservice.kafka.KafkaMessageService;
import com.posthub.postservice.mapper.PostMapper;
import com.posthub.postservice.model.constants.ApiErrorMessage;
import com.posthub.postservice.model.dto.post.PostDTO;
import com.posthub.postservice.model.dto.post.PostSearchDTO;
import com.posthub.postservice.model.entity.Post;
import com.posthub.postservice.model.exception.DataExistException;
import com.posthub.postservice.model.exception.NotFoundException;
import com.posthub.postservice.model.request.post.PostRequest;
import com.posthub.postservice.model.request.post.PostSearchRequest;
import com.posthub.postservice.model.request.post.UpdatePostRequest;
import com.posthub.postservice.model.response.IamResponse;
import com.posthub.postservice.model.response.PaginationResponse;
import com.posthub.postservice.repository.PostRepository;
import com.posthub.postservice.repository.criteria.PostSearchCriteria;
import com.posthub.postservice.service.PostService;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class PostServiceImpl implements PostService {
    private final PostRepository postRepository;
    private final PostMapper postMapper;
    private final KafkaMessageService kafkaMessageService;
    private final IamServiceClient iamServiceClient;

    public PostServiceImpl(
            PostRepository postRepository,
            PostMapper postMapper,
            KafkaMessageService kafkaMessageService,
            IamServiceClient iamServiceClient
    ) {
        this.postRepository = postRepository;
        this.postMapper = postMapper;
        this.kafkaMessageService = kafkaMessageService;
        this.iamServiceClient = iamServiceClient;
    }

    @Override
    public IamResponse<PostDTO> getById(@NotNull Integer postId) {
        Post post = postRepository.findByIdAndDeletedFalse(postId)
                .orElseThrow(() -> new NotFoundException(
                        ApiErrorMessage.POST_NOT_FOUND_BY_ID.getMessage(postId)
                ));

        PostDTO postDTO = postMapper.toPostDTO(post);

        return IamResponse.createSuccessful(postDTO);
    }

    @Override
    public IamResponse<PostDTO> createPost(@NotNull Integer userId, @NotNull PostRequest postRequest) {
        if (postRepository.existsByTitle(postRequest.getTitle())) {
            throw new DataExistException(
                    ApiErrorMessage.POST_ALREADY_EXISTS.getMessage(postRequest.getTitle())
            );
        }

        String username = iamServiceClient.getUsernameById(userId)
                .orElseThrow(() -> new NotFoundException(ApiErrorMessage.USER_NOT_FOUND_BY_ID.getMessage(userId)));

        Post post = postMapper.createPost(userId, username, postRequest);

        Post savedPost = postRepository.save(post);

        kafkaMessageService.sendPostCreatedMessage(userId, savedPost.getId());

        PostDTO postDTO = postMapper.toPostDTO(savedPost);

        return IamResponse.createSuccessful(postDTO);
    }

    @Override
    public IamResponse<PostDTO> updatePost(@NotNull Integer postId, @NotNull UpdatePostRequest request) {
        Post post = postRepository.findByIdAndDeletedFalse(postId)
                .orElseThrow(() -> new NotFoundException(
                        ApiErrorMessage.POST_NOT_FOUND_BY_ID.getMessage(postId)
                ));

        postMapper.updatePost(post, request);
        post.setUpdated(LocalDateTime.now());
        post = postRepository.save(post);

        kafkaMessageService.sendPostUpdatedMessage(post.getAuthorUserId(), post.getId());

        PostDTO postDTO = postMapper.toPostDTO(post);

        return IamResponse.createSuccessful(postDTO);
    }

    @Override
    public void softDeletePost(Integer postId) {
        Post post = postRepository.findByIdAndDeletedFalse(postId)
                .orElseThrow(() -> new NotFoundException(
                        ApiErrorMessage.POST_NOT_FOUND_BY_ID.getMessage(postId)
                ));

        post.setDeleted(true);
        postRepository.save(post);

        kafkaMessageService.sendPostDeletedMessage(post.getAuthorUserId(), post.getId());
    }

    @Override
    public IamResponse<PaginationResponse<PostSearchDTO>> findAllPosts(Pageable pageable) {
        Page<PostSearchDTO> page = postRepository.findAllByDeletedFalse(pageable)
                .map(postMapper::toPostSearchDTO);

        PaginationResponse<PostSearchDTO> response = PaginationResponse.<PostSearchDTO>builder()
                .content(page.getContent())
                .pagination(
                        PaginationResponse.Pagination.builder()
                                .total(page.getTotalElements())
                                .limit(pageable.getPageSize())
                                .page(page.getNumber() + 1)
                                .pages(page.getTotalPages())
                                .build()
                )
                .build();

        return IamResponse.createSuccessful(response);
    }

    @Override
    public IamResponse<PaginationResponse<PostSearchDTO>> findAllPostsByUser(@NotNull Integer userId, Pageable pageable) {
        Page<PostSearchDTO> page = postRepository.findAllByAuthorUserIdAndDeletedFalse(userId, pageable)
                .map(postMapper::toPostSearchDTO);

        PaginationResponse<PostSearchDTO> response = PaginationResponse.<PostSearchDTO>builder()
                .content(page.getContent())
                .pagination(
                        PaginationResponse.Pagination.builder()
                                .total(page.getTotalElements())
                                .limit(pageable.getPageSize())
                                .page(page.getNumber() + 1)
                                .pages(page.getTotalPages())
                                .build()
                )
                .build();

        return IamResponse.createSuccessful(response);
    }

    @Override
    public IamResponse<PaginationResponse<PostSearchDTO>> searchPosts(@NotNull PostSearchRequest request, Pageable pageable) {
        Specification<Post> specification = buildSearchSpecification(request);

        Page<PostSearchDTO> page = postRepository.findAll(specification, pageable)
                .map(postMapper::toPostSearchDTO);

        PaginationResponse<PostSearchDTO> response = PaginationResponse.<PostSearchDTO>builder()
                .content(page.getContent())
                .pagination(
                        PaginationResponse.Pagination.builder()
                                .total(page.getTotalElements())
                                .limit(pageable.getPageSize())
                                .page(page.getNumber() + 1)
                                .pages(page.getTotalPages())
                                .build()
                )
                .build();

        return IamResponse.createSuccessful(response);
    }

    @Override
    public IamResponse<PaginationResponse<PostSearchDTO>> searchPostsByUser(
            @NotNull Integer userId,
            @NotNull PostSearchRequest request,
            Pageable pageable
    ) {
        Specification<Post> specification = buildSearchSpecification(request)
                .and((root, query, cb) -> cb.equal(root.get("authorUserId"), userId));

        Page<PostSearchDTO> page = postRepository.findAll(specification, pageable)
                .map(postMapper::toPostSearchDTO);

        PaginationResponse<PostSearchDTO> response = PaginationResponse.<PostSearchDTO>builder()
                .content(page.getContent())
                .pagination(
                        PaginationResponse.Pagination.builder()
                                .total(page.getTotalElements())
                                .limit(pageable.getPageSize())
                                .page(page.getNumber() + 1)
                                .pages(page.getTotalPages())
                                .build()
                )
                .build();

        return IamResponse.createSuccessful(response);
    }

    private Specification<Post> buildSearchSpecification(PostSearchRequest request) {
        Specification<Post> specification = new PostSearchCriteria(request);

        if (request.getDeleted() == null) {
            specification = specification.and((root, query, cb) -> cb.isFalse(root.get(Post.DELETED_NAME_FIELD)));
        }

        return specification;
    }

    @Override
    public boolean existsById(@NotNull Integer postId) {
        return postRepository.findByIdAndDeletedFalse(postId).isPresent();
    }
}
