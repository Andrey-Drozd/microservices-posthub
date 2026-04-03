package com.posthub.postservice.mapper;

import com.posthub.postservice.model.dto.post.PostDTO;
import com.posthub.postservice.model.dto.post.PostSearchDTO;
import com.posthub.postservice.model.entity.Post;
import com.posthub.postservice.model.request.post.PostRequest;
import com.posthub.postservice.model.request.post.UpdatePostRequest;
import org.hibernate.type.descriptor.DateTimeUtils;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(
        componentModel = "spring",
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
        imports = {DateTimeUtils.class, Object.class}
)
public interface PostMapper {
    PostDTO toPostDTO(Post post);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "created", ignore = true)
    @Mapping(target = "updated", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "authorUserId", source = "authorUserId")
    @Mapping(target = "createdBy", source = "createdBy")
    Post createPost(Integer authorUserId, String createdBy, PostRequest postRequest);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "created", ignore = true)
    @Mapping(target = "updated", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "authorUserId", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    void updatePost(@MappingTarget Post post, UpdatePostRequest request);

    @Mapping(source = "deleted", target = "isDeleted")
    PostSearchDTO toPostSearchDTO(Post post);
}
