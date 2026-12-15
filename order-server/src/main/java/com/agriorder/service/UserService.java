package com.agriorder.service;

import com.agriorder.common.PageResult;
import com.agriorder.dto.UserDTO;
import com.agriorder.dto.UserQuery;
import com.agriorder.vo.UserVO;

public interface UserService {

    PageResult<UserVO> page(UserQuery query);

    UserVO detail(Long id);

    Long create(UserDTO dto, String username, String password);

    void update(Long id, UserDTO dto);

    void updateStatus(Long id, Integer status);

    void updateProfile(UserDTO dto);
}
