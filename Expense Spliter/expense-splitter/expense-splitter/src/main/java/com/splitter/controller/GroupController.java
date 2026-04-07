package com.splitter.controller;

import com.splitter.entity.Group;
import com.splitter.entity.User;
import com.splitter.repository.UserRepository;
import com.splitter.service.GroupService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/groups")
@RequiredArgsConstructor
public class GroupController {

    private final GroupService groupService;
    private final UserRepository userRepository;

    @PostMapping
    public ResponseEntity<Group> createGroup(@RequestBody Map<String, String> body,
                                             @AuthenticationPrincipal UserDetails userDetails) {
        User currentUser = getUser(userDetails);
        Group group = groupService.createGroup(body.get("name"), currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(group);
    }

    @GetMapping
    public ResponseEntity<List<Group>> getMyGroups(@AuthenticationPrincipal UserDetails userDetails) {
        User currentUser = getUser(userDetails);
        return ResponseEntity.ok(groupService.getGroupsForUser(currentUser.getId()));
    }

    @GetMapping("/{groupId}")
    public ResponseEntity<Group> getGroup(@PathVariable Long groupId,
                                          @AuthenticationPrincipal UserDetails userDetails) {
        User currentUser = getUser(userDetails);
        groupService.verifyMembership(groupId, currentUser.getId());
        return ResponseEntity.ok(groupService.getGroupById(groupId));
    }

    @PostMapping("/{groupId}/members")
    public ResponseEntity<?> addMember(@PathVariable Long groupId,
                                       @RequestBody Map<String, String> body,
                                       @AuthenticationPrincipal UserDetails userDetails) {
        User currentUser = getUser(userDetails);
        groupService.addMember(groupId, body.get("email"), currentUser.getId());
        return ResponseEntity.ok(Map.of("message", "Member added successfully"));
    }

    @DeleteMapping("/{groupId}/members/{userId}")
    public ResponseEntity<?> removeMember(@PathVariable Long groupId,
                                          @PathVariable Long userId,
                                          @AuthenticationPrincipal UserDetails userDetails) {
        User currentUser = getUser(userDetails);
        groupService.removeMember(groupId, userId, currentUser.getId());
        return ResponseEntity.ok(Map.of("message", "Member removed"));
    }

    private User getUser(UserDetails userDetails) {
        return userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow();
    }
}
