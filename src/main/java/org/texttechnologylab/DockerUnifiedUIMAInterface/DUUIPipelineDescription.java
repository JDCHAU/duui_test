package org.texttechnologylab.DockerUnifiedUIMAInterface;

import org.apache.commons.compress.compressors.CompressorException;
import org.apache.uima.fit.util.JCasUtil;
import org.apache.uima.jcas.JCas;
import org.texttechnologylab.DockerUnifiedUIMAInterface.driver.DUUIPipelineComponent;
import org.texttechnologylab.duui.ReproducibleAnnotation;

import java.io.IOException;
import java.net.URISyntaxException;
import java.util.Vector;

//管道的描述用于监控和分析
/**
 * Description of a pipeline for the DUUI composer that holds all components.
 */
public class DUUIPipelineDescription {
    private Vector<DUUIPipelineAnnotationComponent> _components;

    // 管道里所有组件
    /**
     * Constructor
     * @param components List of components of the pipeline.
     */
    public DUUIPipelineDescription(Vector<DUUIPipelineAnnotationComponent> components) {
        _components = components;
    }

    /**
     * Get the components of the pipeline.
     * @return List of components.
     */
    public Vector<DUUIPipelineAnnotationComponent> getComponents() {
        return _components;
    }

    // 把管道的描述 从cas提取出来
    // cas有对应可重用描述注解 拿出来放到线程安全的vector
    public static DUUIPipelineDescription fromJCas(JCas jc) throws CompressorException, URISyntaxException, IOException {
        Vector<DUUIPipelineAnnotationComponent> components = new Vector<>();
        for(ReproducibleAnnotation ann : JCasUtil.select(jc,ReproducibleAnnotation.class)) {
            components.add(new DUUIPipelineAnnotationComponent(ann));
        }
// 按时间顺序排序所有描述 包装成DUUI管道描述
        components.sort((a,b) -> {
            Long timeA = a.getAnnotation().getTimestamp();
            Long timeB = b.getAnnotation().getTimestamp();
            return timeA.compareTo(timeB);
        });
        return new DUUIPipelineDescription(components);
    }
}
