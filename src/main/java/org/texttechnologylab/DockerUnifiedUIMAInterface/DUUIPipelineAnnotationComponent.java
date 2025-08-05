package org.texttechnologylab.DockerUnifiedUIMAInterface;

import org.apache.commons.compress.compressors.CompressorException;
import org.texttechnologylab.DockerUnifiedUIMAInterface.driver.DUUIPipelineComponent;
import org.texttechnologylab.duui.ReproducibleAnnotation;

import java.io.IOException;
import java.net.URISyntaxException;

public class DUUIPipelineAnnotationComponent {
    // uima自带的可复现类型的注解使用的类（pipeline 哪个 component）
    //
    //配置参数（例如输入路径、模型路径、参数设置等）
    //
    //组件状态（有时包括中间数据或种子参数）
    private ReproducibleAnnotation _annotation;

    // 要把刚才那些东西 解码出来
    private DUUIPipelineComponent _decoded;

    public DUUIPipelineAnnotationComponent(ReproducibleAnnotation ann) throws CompressorException, URISyntaxException, IOException {
        _annotation = ann;

        // 从其中的 JSON 表达式（通常是 Base64 + 压缩过的）还原出实际组件 DUUIPipelineComponent。
        //
        //getDescription() 获取的是 JSON 表达；
        //
        //getCompression() 提供压缩格式（如 gzip、bzip2 等）；
        //
        //fromEncodedJson(...) 是解码还原逻辑。
        _decoded = DUUIPipelineComponent.fromEncodedJson(ann.getDescription(), ann.getCompression());
    }

    public DUUIPipelineComponent getComponent() {
        return _decoded;
    }

    public ReproducibleAnnotation getAnnotation() {
        return _annotation;
    }
}
