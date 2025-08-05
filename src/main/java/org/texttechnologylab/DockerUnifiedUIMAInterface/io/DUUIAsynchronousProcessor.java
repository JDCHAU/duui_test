package org.texttechnologylab.DockerUnifiedUIMAInterface.io;

import org.apache.uima.jcas.JCas;
import org.texttechnologylab.DockerUnifiedUIMAInterface.monitoring.AdvancedProgressMeter;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.LongStream;

/**
 * Class for asynchronous processing of DUUI readers
 * @author Giuseppe Abrami
 */
public class DUUIAsynchronousProcessor {

//    DUUIAsynchronousProcessor 主要用于协调多个 DUUICollectionReader 实例的并行读取操作，实现了从多个数据源（如文件夹、数据库、异步源等）异步、交错地读取文档并填充到 UIMA 的 CAS 对象。
//
//    它是一个异步集合读取的调度器，可以同时处理多个数据源，并对所有数据源的读取进度统一管理和展示。


    // 能计算文件总数
    // 记录所有读取器


    // Set for readers
    private Set<DUUICollectionReader> readerSet = new HashSet<>(0);

    // max length of all collection readers
    private long lMax = -1;

    /**
     * Constructor
     *
     * @param pSet
     */
    public DUUIAsynchronousProcessor(Set<DUUICollectionReader> pSet) {

        this.readerSet = pSet;

        System.out.printf("Found %d elements in total!", getSumMax());
    }

    /**
     * Constructor
     * @param pValues
     */
    public DUUIAsynchronousProcessor(DUUICollectionReader... pValues) {

        for (DUUICollectionReader pValue : pValues) {
            readerSet.add(pValue);
        }

        System.out.printf("Found %d elements in total!", getSumMax());
    }

    /**
     * return the current progress
     * @return
     */
    public AdvancedProgressMeter getProgress() {

        long lDone = readerSet.stream().flatMapToLong(r -> LongStream.of(r.getDone())).sum();
        AdvancedProgressMeter pProgress = new AdvancedProgressMeter(getSumMax());
        pProgress.setDone(lDone);
        pProgress.setLeft(getSumMax() - lDone);

        return pProgress;
    }

    /**
     * Sum all sizes
     * @return
     */
    private long getSumMax() {
        if (lMax < 0) {
            lMax = readerSet.stream().flatMapToLong(r -> LongStream.of(r.getSize())).sum();
        }
        return lMax;
    }

    /**
     * Return the next CAS-object
     * @param empty
     * @return
     */
    public boolean getNextCAS(JCas empty) {

        Optional<DUUICollectionReader> readers = this.readerSet.stream().filter(reader -> reader.hasNext()).findFirst();

        if (!readers.isEmpty()) {
            DUUICollectionReader pReader = readers.get();
            pReader.getNextCas(empty);
        }

        return !readers.isEmpty();

    }

    /**
     * Is the processor, means all collection readers finish?
     * @return
     */
    public boolean isFinish() {
        boolean bReturn = true;
        for (DUUICollectionReader duuiCollectionReader : readerSet) {
            if (bReturn) {
                bReturn = !duuiCollectionReader.hasNext();
            }
        }
        return bReturn;
    }


}
