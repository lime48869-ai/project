package com.agriorder.utils;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("收货隐私脱敏规则测试")
class PrivacyUtilsTest {

    @Test
    @DisplayName("姓名、手机号、地址按最小可见原则脱敏")
    void masksPersonalFields() {
        assertEquals("李**", PrivacyUtils.maskName("李思远"));
        assertEquals("张*", PrivacyUtils.maskName("张三"));
        assertEquals("139****0008", PrivacyUtils.maskPhone("13900000008"));
        assertEquals("贵州大学东区 3****", PrivacyUtils.maskAddress("贵州大学东区 3 号宿舍楼 502"));
        assertNull(PrivacyUtils.maskPhone(null));
    }
}
