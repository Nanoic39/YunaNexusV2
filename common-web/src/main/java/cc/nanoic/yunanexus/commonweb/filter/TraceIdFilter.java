package cc.nanoic.yunanexus.commonweb.filter;

import cc.nanoic.yunanexus.commoncore.trace.TraceId;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NullMarked;
import org.springframework.core.Ordered;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 请求追踪过滤器<br/>
 * 优先复用上游服务传递的合法 TraceId, 异常时自行生成
 */
@NullMarked
public class TraceIdFilter extends OncePerRequestFilter implements Ordered {

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String traceId = TraceId.resolve(request.getHeader(TraceId.HEADER));

        request.setAttribute(TraceId.ATTRIBUTE, traceId);

        response.setHeader(TraceId.HEADER, traceId);

        filterChain.doFilter(request, response);
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
