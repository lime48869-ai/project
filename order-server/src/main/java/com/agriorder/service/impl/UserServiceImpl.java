package com.agriorder.service.impl;

import com.agriorder.common.PageResult;
import com.agriorder.common.RoleEnum;
import com.agriorder.common.UserContext;
import com.agriorder.dto.UserDTO;
import com.agriorder.dto.UserQuery;
import com.agriorder.entity.SysUser;
import com.agriorder.exception.BusinessException;
import com.agriorder.mapper.SysUserMapper;
import com.agriorder.service.UserService;
import com.agriorder.vo.UserVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public PageResult<UserVO> page(UserQuery query) {
        LambdaQueryWrapper<SysUser> w = Wrappers.<SysUser>lambdaQuery()
                .and(query.getKeyword() != null && !query.getKeyword().isBlank(),
                        q -> q.like(SysUser::getUsername, query.getKeyword())
                                .or().like(SysUser::getRealName, query.getKeyword())
                                .or().like(SysUser::getOrgName, query.getKeyword()))
                .eq(query.getRole() != null && !query.getRole().isBlank(), SysUser::getRole, query.getRole())
                .eq(query.getStatus() != null, SysUser::getStatus, query.getStatus())
                .orderByDesc(SysUser::getCreatedAt);
        Page<SysUser> page = userMapper.selectPage(new Page<>(query.getPageNum(), query.getPageSize()), w);
        List<UserVO> list = page.getRecords().stream().map(AuthServiceImpl::toVO).toList();
        return PageResult.of(page.getTotal(), query.getPageNum(), query.getPageSize(), list);
    }

    @Override
    public UserVO detail(Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw BusinessException.notFound("用户不存在");
        }
        return AuthServiceImpl.toVO(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(UserDTO dto, String username, String password) {
        if (userMapper.selectCount(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, username)) > 0) {
            throw BusinessException.conflict("用户名已存在");
        }
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRealName(dto.getRealName());
        user.setNickname(dto.getNickname() == null || dto.getNickname().isBlank()
                ? dto.getRealName() : dto.getNickname());
        user.setRole(dto.getRole() == null ? "STUDENT" : dto.getRole());
        user.setPhone(dto.getPhone());
        user.setOrgName(dto.getOrgName());
        user.setStatus(0);
        userMapper.insert(user);
        return user.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, UserDTO dto) {
        SysUser exists = userMapper.selectById(id);
        if (exists == null) {
            throw BusinessException.notFound("用户不存在");
        }
        SysUser user = new SysUser();
        user.setId(id);
        user.setRealName(dto.getRealName());
        user.setNickname(dto.getNickname() == null || dto.getNickname().isBlank()
                ? dto.getRealName() : dto.getNickname());
        user.setPhone(dto.getPhone());
        user.setOrgName(dto.getOrgName());
        user.setAvatar(dto.getAvatar());
        if (dto.getRole() != null) {
            user.setRole(dto.getRole());
        }
        userMapper.updateById(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw BusinessException.badRequest("状态只能是 0 或 1");
        }
        if (id.equals(UserContext.getUserId()) && status == 1) {
            throw BusinessException.conflict("不能禁用当前登录账号");
        }
        if (userMapper.selectById(id) == null) {
            throw BusinessException.notFound("用户不存在");
        }
        SysUser user = new SysUser();
        user.setId(id);
        user.setStatus(status);
        userMapper.updateById(user);
        log.info("用户状态变更: id={}, status={}", id, status);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateProfile(UserDTO dto) {
        SysUser user = new SysUser();
        user.setId(UserContext.getUserId());
        user.setRealName(dto.getRealName());
        user.setNickname(dto.getNickname() == null || dto.getNickname().isBlank()
                ? dto.getRealName() : dto.getNickname());
        user.setPhone(dto.getPhone());
        user.setOrgName(dto.getOrgName());
        user.setAvatar(dto.getAvatar());
        userMapper.updateById(user);
    }
}
