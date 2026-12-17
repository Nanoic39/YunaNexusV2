package cc.nanoic.yunanexus.yunagateway.resolver;

import cc.nanoic.yunanexus.commoncore.error.ErrorCode;
import org.jspecify.annotations.NullMarked;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;

/**
 * 网关异常解析结果<br/>
 * 同一业务错误可能对应不同的 HTTP 状态，保留框架提供的响应信息。
 *
 * @param errorCode 业务错误定义
 * @param status    实际 HTTP 响应状态
 * @param headers   需要保留的响应头
 */
@NullMarked
public record ResolvedError(
        ErrorCode errorCode,
        HttpStatusCode status,
        HttpHeaders headers
) {

    /**
     * 使用业务错误定义中的默认 HTTP 状态创建解析结果
     *
     * @param errorCode 业务错误定义
     * @return 异常解析结果
     */
    public static ResolvedError of(ErrorCode errorCode) {
        return new ResolvedError(
                errorCode,
                HttpStatusCode.valueOf(errorCode.getHttpStatus()),
                new HttpHeaders()
        );
    }

}
