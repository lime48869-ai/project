package com.agriorder.service.impl;

import com.agriorder.common.RoleEnum;
import com.agriorder.common.UserContext;
import com.agriorder.dto.LoginDTO;
import com.agriorder.dto.RegisterDTO;
import com.agriorder.entity.SysUser;
import com.agriorder.exception.BusinessException;
import com.agriorder.mapper.SysUserMapper;
import com.agriorder.service.AuthService;
import com.agriorder.utils.JwtUtils;
import com.agriorder.vo.LoginVO;
import com.agriorder.vo.UserVO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;

    @Override
    public LoginVO login(LoginDTO dto) {
        SysUser user = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, dto.getUsername().trim()));
        if (user == null || !passwordEncoder.matches(dto.getPassword(), user.getPasswordHash())) {
            throw BusinessException.badRequest("用户名或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 1) {
            throw BusinessException.forbidden("账号已被禁用，请联系管理员");
        }
        String token = jwtUtils.generateToken(user.getId(), user.getUsername(), user.getRole());
        LoginVO vo = new LoginVO();
        vo.setToken(token);
        vo.setExpiresIn(jwtUtils.getExpireSeconds());
        vo.setUser(toVO(user));
        log.info("登录成功: {} ({})", user.getUsername(), user.getRole());
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO register(RegisterDTO dto) {
        Long exists = userMapper.selectCount(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, dto.getUsername()));
        if (exists != null && exists > 0) {
            throw BusinessException.conflict("用户名已存在");
        }
        SysUser user = new SysUser();
        user.setUsername(dto.getUsername().trim());
        user.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        user.setRealName(dto.getRealName());
        user.setNickname(dto.getRealName());
        user.setRole(dto.getRole());
        user.setPhone(dto.getPhone());
        user.setOrgName(dto.getOrgName());
        user.setStatus(0);
        userMapper.insert(user);
        log.info("新用户注册: {} ({})", user.getUsername(), user.getRole());
        return toVO(user);
    }

    @Override
    public UserVO currentUser() {
        Long id = UserContext.getUserId();
        if (id == null) {
            throw BusinessException.unauthorized("请先登录");
        }
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw BusinessException.unauthorized("用户不存在");
        }
        return toVO(user);
    }

    public static UserVO toVO(SysUser user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setNickname(user.getNickname());
        vo.setRole(user.getRole());
        vo.setRoleName(RoleEnum.labelOf(user.getRole()));
        vo.setPhone(user.getPhone());
        vo.setOrgName(user.getOrgName());
        vo.setAvatar(user.getAvatar());
        vo.setStatus(user.getStatus());
        vo.setCreatedAt(user.getCreatedAt());
        return vo;
    }
}
