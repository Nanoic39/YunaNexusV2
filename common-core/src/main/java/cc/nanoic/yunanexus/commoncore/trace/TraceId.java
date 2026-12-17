package cc.nanoic.yunanexus.commoncore.trace;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.UUID;
import java.util.regex.Pattern;

@NullMarked
public final class TraceId {

    /** 请求及响应携带的追踪标识头 */
    public static final String HEADER = "X-Trace-Id";

    /** 上下文中的追踪标识属性名称 */
    public static final String ATTRIBUTE = "traceId";

    /** 追踪标识格式 */
    private static final Pattern FORMAT = Pattern.compile("[0-9a-f]{32}");

    /**
     * 全零标识为无效追踪标识
     */
    private static final String INVALID = "00000000000000000000000000000000";

    private TraceId() {}

    /**
     * 生成新的 traceId
     * @return 32 位小写十六进制Id
     */
    public static String generate() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    public static boolean isValid(@Nullable String tid) {
        return tid != null
                && tid.length() == 32
                && FORMAT.matcher(tid).matches()
                && !INVALID.equals(tid);
    }

    /**
     * traceId选择<br/>
     * 若上游存在且合法则直接使用上游传递, 否则自行生成新的可用Id
     * @param tid 上游traceId
     * @return 可用的traceId
     */
    public static String resolve(@Nullable String tid) {
        return isValid(tid) ? tid : generate();
    }
}
