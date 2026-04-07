package com.splitter.service;

import com.splitter.entity.Group;
import com.splitter.entity.GroupMember;
import com.splitter.entity.User;
import com.splitter.repository.GroupMemberRepository;
import com.splitter.repository.GroupRepository;
import com.splitter.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class GroupService {

    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final UserRepository userRepository;

    @Transactional
    public Group createGroup(String name, User creator) {
        Group group = Group.builder()
                .name(name)
                .createdBy(creator)
                .build();
        group = groupRepository.save(group);

        GroupMember member = GroupMember.builder()
                .group(group)
                .user(creator)
                .build();
        groupMemberRepository.save(member);

        return group;
    }

    public List<Group> getGroupsForUser(Long userId) {
        return groupRepository.findGroupsByUserId(userId);
    }

    public Group getGroupById(Long groupId) {
        return groupRepository.findById(groupId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found"));
    }

    @Transactional
    public void addMember(Long groupId, String email, Long requestingUserId) {
        Group group = getGroupById(groupId);

        if (!group.getCreatedBy().getId().equals(requestingUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the group creator can add members");
        }

        User userToAdd = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No user found with that email"));

        if (groupMemberRepository.existsByGroupIdAndUserId(groupId, userToAdd.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "User is already in this group");
        }

        GroupMember newMember = GroupMember.builder()
                .group(group)
                .user(userToAdd)
                .build();
        groupMemberRepository.save(newMember);
    }

    @Transactional
    public void removeMember(Long groupId, Long userId, Long requestingUserId) {
        Group group = getGroupById(groupId);

        if (!group.getCreatedBy().getId().equals(requestingUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the group creator can remove members");
        }

        if (userId.equals(group.getCreatedBy().getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Creator cannot be removed from the group");
        }

        groupMemberRepository.deleteByGroupIdAndUserId(groupId, userId);
    }

    public void verifyMembership(Long groupId, Long userId) {
        if (!groupMemberRepository.existsByGroupIdAndUserId(groupId, userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not a member of this group");
        }
    }
}
