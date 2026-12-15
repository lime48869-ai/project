package com.agriorder.utils;

/**
 * 个人信息脱敏工具。
 * <p>
 * 用于「非授权视角」下的展示：商户在平台配送订单中不应看到收货人真实姓名、
 * 手机号与门牌地址；状态日志中的操作人也不应暴露学生身份。
 */
public final class PrivacyUtils {

    private PrivacyUtils() {
    }

    /** 姓名脱敏：张三 → 张*，欧阳修 → 欧**，单字保持原样 */
    public static String maskName(String name) {
        if (name == null || name.isBlank()) {
            return name;
        }
        String n = name.trim();
        if (n.length() <= 1) {
            return n;
        }
        return n.charAt(0) + "*".repeat(n.length() - 1);
    }

    /** 手机号脱敏：13812348934 → 138****8934 */
    public static String maskPhone(String phone) {
        if (phone == null) {
            return null;
        }
        String p = phone.trim();
        if (p.length() < 8) {
            return p.isEmpty() ? p : p.charAt(0) + "****";
        }
        return p.substring(0, 3) + "****" + p.substring(p.length() - 4);
    }

    /**
     * 地址脱敏：只保留到园区/校区级别。
     * 例如「贵州大学东区 3 号宿舍楼 502」→「贵州大学东区****」
     */
    public static String maskAddress(String address) {
        if (address == null || address.isBlank()) {
            return address;
        }
        String a = address.trim();
        int cut = Math.min(8, a.length());
        return a.substring(0, cut) + "****";
    }
}
