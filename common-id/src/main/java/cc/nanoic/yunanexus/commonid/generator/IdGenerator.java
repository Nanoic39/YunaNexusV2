package cc.nanoic.yunanexus.commonid.generator;

/**
 * 业务模块的 ID 生成器<br/>
 * 每个生成器在初始化时绑定一个业务模块,
 * 需要支持并发调用并保证同一模块的所有实例签发的 ID 互不重复,
 * 不同模块允许使用相同的 ID
 */
public interface IdGenerator {

    /**
     * 为当前业务模块生成一个新的 ID
     * @return 业务模块内唯一 ID
     */
    long nextId();
}
