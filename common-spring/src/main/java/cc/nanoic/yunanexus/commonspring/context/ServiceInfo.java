package cc.nanoic.yunanexus.commonspring.context;

/**
 * 当前运行服务的基础信息
 *
 * @param name 服务名称
 */
public record ServiceInfo(String name) {

    public ServiceInfo {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("服务名称不能为空");
        }

        name = name.strip();
    }
}
