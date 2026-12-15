package com.agriorder.service;

import com.agriorder.dto.AddressDTO;
import com.agriorder.entity.UserAddress;

import java.util.List;

public interface AddressService {

    List<UserAddress> list();

    Long create(AddressDTO dto);

    void update(Long id, AddressDTO dto);

    void delete(Long id);

    void setDefault(Long id);
}
