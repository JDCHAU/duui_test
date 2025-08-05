package org.texttechnologylab.DockerUnifiedUIMAInterface.segmentation;

import org.apache.uima.UIMAException;
import org.apache.uima.jcas.JCas;

import java.io.Serializable;

public interface IDUUISegmentationStrategy extends Serializable {
    // Set a new JCas to be processed 新建一个jcas 用于分段
    void initialize(JCas jCas) throws UIMAException;

    // Get final JCas with the generated annotations  标注过的jcas
    void finalize(JCas jCas);

    // Get next segment of the JCas 获取jcas的下一段
    JCas getNextSegment();

    // Merge the segmented JCas back into the output JCas 汇总
    void merge(JCas jCasSegment);

    // Add a segmentation user rule
    void addSegmentationRule(IDUUISegmentationRule rule);
}
