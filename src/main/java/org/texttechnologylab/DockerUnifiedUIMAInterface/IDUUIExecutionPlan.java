package org.texttechnologylab.DockerUnifiedUIMAInterface;

import org.apache.uima.jcas.JCas;

import java.util.List;
import java.util.concurrent.Future;

/**
 * Interface for execution plans of the DUUI composer pipleine.
 */
public interface IDUUIExecutionPlan {
    // 返回一个列表，代表在当前执行完成后，接下来要运行的子执行计划。
//这让整个管道可以以图（或链）状的方式动态展开：一个组件的输出可能触发多个下游组件。
    public List<IDUUIExecutionPlan> getNextExecutionPlans();
//合并结果
    public Future<IDUUIExecutionPlan> awaitMerge();
// 获取jcas对象
    public JCas getJCas();
    //知道是哪个管道部分
    public DUUIComposer.PipelinePart getPipelinePart();
}
