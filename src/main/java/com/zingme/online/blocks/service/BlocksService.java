package com.zingme.online.blocks.service;

import com.zingme.online.blocks.model.Blocks;
import com.zingme.online.blocks.repository.BlocksRepository;
import com.zingme.online.blocks.dto.BlockedUserResponse;
//import com.zingme.online.profile.service.ProfileRedisService;
import com.zingme.online.users.model.Users;
import com.zingme.online.users.repository.UsersRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class BlocksService {

    private final BlocksRepository blockRepository;
    private final UsersRepository userRepository;
//    private final ProfileRedisService profileRedisService;

    @Transactional
    public Object blockUser(String blockerId, String blockedId) {

        if (blockerId.equals(blockedId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Không thể tự chặn chính mình"
            );
        }

        Users blocker = userRepository.findById(blockerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Người dùng không tồn tại"
                ));

        Users blocked = userRepository.findById(blockedId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Người dùng không tồn tại"
                ));

        boolean existing = blockRepository
                .existsByBlockerIdAndBlockedId(blockerId, blockedId);

        if (existing) {
            return Map.of(
                    "message",
                    "Đã chặn người dùng này trước đó"
            );
        }

        Blocks block = new Blocks();
        block.setBlockerId(blockerId);
        block.setBlockedId(blockedId);

        Blocks savedBlock = blockRepository.save(block);

//        profileRedisService.invalidateProfileByUsername(blocker.getUsername());
//        profileRedisService.invalidateProfileByUsername(blocked.getUsername());

        return savedBlock;
    }

    @Transactional
    public Map<String, Object> unblockUser(
            String blockerId,
            String blockedId
    ) {

        boolean existing = blockRepository
                .existsByBlockerIdAndBlockedId(blockerId, blockedId);

        if (!existing) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not allowed to unblock this user"
            );
        }

        blockRepository.deleteByBlockerIdAndBlockedId(
                blockerId,
                blockedId
        );

        return Map.of("message", "Unblocked successfully");
    }

    // CHECK BLOCK
    public boolean isBlocked(String userAId, String userBId) {

        return blockRepository.isBlocked(userAId, userBId);
    }

    // GET MY BLOCKED LIST
    public Map<String, Object> getMyBlockedList(
            String blockerId,
            int page,
            int limit
    ) {

        page = Math.max(page, 1);
        limit = Math.max(limit, 1);

        PageRequest pageable = PageRequest.of(
                page - 1,
                limit,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        Page<BlockedUserResponse> result =
                blockRepository.findMyBlockedList(blockerId, pageable);

        return Map.of(
                "data", result.getContent(),
                "total", result.getTotalElements(),
                "page", page,
                "limit", limit,
                "totalPages", result.getTotalPages()
        );
    }
}