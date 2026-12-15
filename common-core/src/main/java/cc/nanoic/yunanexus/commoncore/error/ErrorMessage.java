package cc.nanoic.yunanexus.commoncore.error;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Objects;

/**
 * 异常消息格式化工具
 * 统一解析异常类型、发生位置及错误描述
 */
public final class ErrorMessage {
    // 构造函数
    private ErrorMessage() {
    }

    /**
     * 格式化异常诊断消息
     * @param serviceName 服务名称
     * @param location 可公开的错误位置
     * @param reason 可公开的错误原因
     * @return 格式化后的诊断消息
     */
    public static String formatResponse(
            String serviceName,
            String location,
            String reason) {
        return "[%s] [%s] %s".formatted(
                Objects.requireNonNull(serviceName, "serviceName"),
                Objects.requireNonNull(location, "location"),
                Objects.requireNonNull(reason, "reason")
        );
    }

    /**
     * 格式化内部异常诊断信息<br/>
     * 保留原始异常、调用堆栈、因果异常及被抑制异常, 处理结果仅写入内存，持久化前由诊断模块完成脱敏
     * @param serviceName 当前服务名称
     * @param throwable 原始异常
     * @return 异常诊断文本
     */
    public static String format(
            String serviceName,
            Throwable throwable
    ) {
        Objects.requireNonNull(serviceName, "serviceName");
        Objects.requireNonNull(throwable, "throwable");

        StringWriter buffer = new StringWriter();

        try (PrintWriter writer = new PrintWriter(buffer)) {
            writer.printf("[%s]%n", serviceName);
            throwable.printStackTrace(writer);
        }

        return buffer.toString().stripTrailing();
    }
}
