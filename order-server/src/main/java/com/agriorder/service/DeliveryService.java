package com.agriorder.service;

import com.agriorder.vo.TaskVO;

import java.util.List;

public interface DeliveryService {

    List<TaskVO> tasks(String status, String keyword);

    List<TaskVO> myTasks();

    TaskVO byOrder(Long orderId);

    void claim(Long taskId);

    void complete(Long taskId);

    void reject(Long taskId, String reason);
}
