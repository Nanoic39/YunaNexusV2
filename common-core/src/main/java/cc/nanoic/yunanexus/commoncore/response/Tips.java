package cc.nanoic.yunanexus.commoncore.response;

/**
 * 面向用户的提示，客户端可以根据类型选择展示方式。<br/>
 * 毕竟是Return数据的简单提示, 我觉得直接使用String即可, 不需要支持Markdown。
 * 后续通知模块实现类似功能时再让通知支持Markdown语法即可
 *
 * @param type    提示类型名称，null或为空使用 DEFAULT
 * @param content 用户可见的文案文本
 */
public record Tips(String type, String content) {
    public enum Type {
        DEFAULT,
        MESSAGE, // 全局提示
        NOTIFICATION, // 通知提示框
        ALERT, // 警告提示
        MODAL // 模态对话框
    }

    /**
     * 构造函数 设置Tips类型
     *
     * @code type - 类型编码, 如果为null或空则设置为默认, 否则进行格式化
     */
    public Tips {
        // 如果类型是空就调整为默认
        // 否则格式化(去除字符串首尾的所有 Unicode 空白字符)后使用
        type = (type == null || type.isBlank()) ? Type.DEFAULT.name() : type.strip();
    }

    /**
     * 只传递内容时使用默认Type构造Tips
     *
     * @param content 具体提示内容
     * @return 构造好的 Tips
     */
    public static Tips of(String content) {
        return new Tips(Type.DEFAULT.name(), content);
    }

    /**
     * 传递代码中存在类型的Tips构造
     *
     * @param type    使用的提示类型
     * @param content 内容文本
     * @return 构造好的 Tips
     */
    public static Tips of(Type type, String content) {
        return new Tips(type == null ? null : type.name(), content);
    }

    /**
     * 使用自定义类型名称
     *
     * @param type    自定义的提示类型，注意区分类型的大小写
     * @param content 内容文本
     */
    public static Tips ofType(String type, String content) {
        return new Tips(type, content);
    }

}
