package com.agriorder.service.impl;

import com.agriorder.common.UserContext;
import com.agriorder.dto.AddressDTO;
import com.agriorder.entity.UserAddress;
import com.agriorder.exception.BusinessException;
import com.agriorder.mapper.UserAddressMapper;
import com.agriorder.service.AddressService;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AddressServiceImpl implements AddressService {

    private final UserAddressMapper addressMapper;

    @Override
    public List<UserAddress> list() {
        return addressMapper.selectList(Wrappers.<UserAddress>lambdaQuery()
                .eq(UserAddress::getStudentId, UserContext.getUserId())
                .orderByDesc(UserAddress::getIsDefault)
                .orderByDesc(UserAddress::getId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(AddressDTO dto) {
        Long studentId = UserContext.getUserId();
        long count = addressMapper.selectCount(Wrappers.<UserAddress>lambdaQuery()
                .eq(UserAddress::getStudentId, studentId));
        UserAddress address = new UserAddress();
        address.setStudentId(studentId);
        address.setReceiverName(dto.getReceiverName());
        address.setReceiverPhone(dto.getReceiverPhone());
        address.setAddress(dto.getAddress());
        // 首个地址自动设为默认
        address.setIsDefault(dto.getIsDefault() != null && dto.getIsDefault() == 1 || count == 0 ? 1 : 0);
        addressMapper.insert(address);
        if (address.getIsDefault() == 1) {
            clearOtherDefault(address.getId(), studentId);
        }
        return address.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, AddressDTO dto) {
        requireOwn(id);
        UserAddress address = new UserAddress();
        address.setId(id);
        address.setReceiverName(dto.getReceiverName());
        address.setReceiverPhone(dto.getReceiverPhone());
        address.setAddress(dto.getAddress());
        if (dto.getIsDefault() != null) {
            address.setIsDefault(dto.getIsDefault() == 1 ? 1 : 0);
        }
        addressMapper.updateById(address);
        if (dto.getIsDefault() != null && dto.getIsDefault() == 1) {
            clearOtherDefault(id, UserContext.getUserId());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        requireOwn(id);
        addressMapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setDefault(Long id) {
        requireOwn(id);
        UserAddress address = new UserAddress();
        address.setId(id);
        address.setIsDefault(1);
        addressMapper.updateById(address);
        clearOtherDefault(id, UserContext.getUserId());
    }

    private void clearOtherDefault(Long keepId, Long studentId) {
        addressMapper.update(null, Wrappers.<UserAddress>lambdaUpdate()
                .set(UserAddress::getIsDefault, 0)
                .eq(UserAddress::getStudentId, studentId)
                .ne(UserAddress::getId, keepId));
    }

    private UserAddress requireOwn(Long id) {
        UserAddress address = addressMapper.selectById(id);
        if (address == null) {
            throw BusinessException.notFound("地址不存在");
        }
        if (!address.getStudentId().equals(UserContext.getUserId())) {
            throw BusinessException.forbidden("无权操作他人地址");
        }
        return address;
    }
}
