package org.texttechnologylab.DockerUnifiedUIMAInterface.driver;

import org.apache.commons.compress.compressors.CompressorException;
import org.apache.commons.compress.compressors.CompressorStreamFactory;
import org.apache.uima.cas.CASException;
import org.apache.uima.jcas.JCas;
import org.apache.uima.resource.ResourceInitializationException;
import org.apache.uima.resource.metadata.TypeSystemDescription;
import org.javatuples.Triplet;
import org.texttechnologylab.DockerUnifiedUIMAInterface.DUUIComposer;
import org.texttechnologylab.DockerUnifiedUIMAInterface.DUUICompressionHelper;
import org.texttechnologylab.DockerUnifiedUIMAInterface.IDUUICommunicationLayer;
import org.texttechnologylab.DockerUnifiedUIMAInterface.connection.DUUIWebsocketAlt;
import org.texttechnologylab.DockerUnifiedUIMAInterface.connection.IDUUIConnectionHandler;
import org.texttechnologylab.DockerUnifiedUIMAInterface.lua.DUUILuaContext;
import org.texttechnologylab.DockerUnifiedUIMAInterface.pipeline_storage.DUUIPipelineDocumentPerformance;
import org.texttechnologylab.DockerUnifiedUIMAInterface.segmentation.DUUISegmentationStrategy;
import org.xml.sax.SAXException;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.nio.file.Path;
import java.security.InvalidParameterException;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 *
 * @author Alexander Leonhardt
 */
public class DUUIRemoteDriver implements IDUUIDriverInterface {
    // uuid -- 实例化的组件
    private HashMap<String, InstantiatedComponent> _components;
    private HttpClient _client;
    private IDUUIConnectionHandler _wsclient = null;
    private DUUICompressionHelper _helper;
    private DUUILuaContext _luaContext;

// 同样是静态内部类 远程组件
    // ！！！ 建造者设计模式

    public static class Component {
        private DUUIPipelineComponent component;
//  构造器 一次一个url
        public Component(String url) throws URISyntaxException, IOException {
            component = new DUUIPipelineComponent();
            component.withUrl(url);
        }
        //  构造器 多个url 同时
        public Component(String... url) throws URISyntaxException, IOException {
            component = new DUUIPipelineComponent();
            List<String> pList = new ArrayList<>();
            for (String s : url) {
                pList.add(s);
            }
            component.withUrls(pList);
        }
        //  构造器 同时
        public Component(List<String> urls) throws URISyntaxException, IOException {
            component = new DUUIPipelineComponent();
            component.withUrls(urls);
        }
        //  构造器 传入组件
        public Component(DUUIPipelineComponent pComponent) throws URISyntaxException, IOException {
            component = pComponent;
        }

        public Component withScale(int scale) {
            component.withScale(scale);
            return this;
        }

        public Component withIgnoring200Error(boolean bValue) {
            component.withIgnoringHTTP200Error(bValue);
            return this;
        }
// 给描述
        public Component withDescription(String description) {
            component.withDescription(description);
            return this;
        }
//给参数
        public Component withParameter(String key, String value) {
            component.withParameter(key, value);
            return this;
        }
//给 原始view名
        public Component withView(String viewName) {
            component.withView(viewName);
            return this;
        }
        //给 原始view名
        public Component withSourceView(String viewName) {
            component.withSourceView(viewName);
            return this;
        }
        //给 目标view名
        public Component withTargetView(String viewName) {
            component.withTargetView(viewName);
            return this;
        }
//使用websocket 持久化连接
        public Component withWebsocket(boolean b) {
            component.withWebsocket(b);
            return this;
        }
        //使用websocket 持久化连接 给出套接字参数
        public Component withWebsocket(boolean b, int elements) {
            component.withWebsocket(b, elements);
            return this;
        }
// 分段策略
        public Component withSegmentationStrategy(DUUISegmentationStrategy strategy) {
            component.withSegmentationStrategy(strategy);
            return this;
        }
// 用任一种子策略
        public <T extends DUUISegmentationStrategy> Component withSegmentationStrategy(Class<T> strategyClass) throws InstantiationException, IllegalAccessException, NoSuchMethodException, InvocationTargetException {
            component.withSegmentationStrategy(strategyClass.getDeclaredConstructor().newInstance());
            return this;
        }
// driver为 DUUIPipelineComponent 绑定好一系列参数 返回 DUUIPipelineComponent
        public DUUIPipelineComponent build() {
            component.withDriver(DUUIRemoteDriver.class);
            return component;
        }
// 给名字
        public Component withName(String name) {
            component.withName(name);
            return this;
        }
    }



    //--------------------------------------------------------------------------------------------------------------
    public void setLuaContext(DUUILuaContext luaContext) {
        _luaContext = luaContext;
    }

    // 实例化过程  作为 ConcurrentLinkedQueue 中的工作实例之一，由 InstantiatedComponent 管理并轮询使用
    private static class ComponentInstance implements IDUUIUrlAccessible {
        // 远程组件定位符 实例绑定的远程组件地址
        String _url;
        // websocket 连接 管理
        IDUUIConnectionHandler _handler;
        // 沟通层 封装lua 脚本 将JCas对象序列化成JSON或XMI
        //
        //将远程返回的JSON/XMI反序列化成JCas
        //
        //作用：它是Java <-> 远程服务 的桥梁，内含：
        //
        //Lua序列化脚本
        //
        //结构定义
        //
        //参数模板
        IDUUICommunicationLayer _communication_layer;

        // 构造器 作为实例必须给url http通信层
        ComponentInstance(String val, IDUUICommunicationLayer layer) {
            _url = val;
            _communication_layer = layer;
            _handler = null;
        }
        // 构造器 作为实例必须给url http通信层 和 websocket层
        ComponentInstance(String val, IDUUICommunicationLayer layer, IDUUIConnectionHandler handler) {
            _url = val;
            _handler = handler;
            _communication_layer = layer;
        }

        public IDUUICommunicationLayer getCommunicationLayer() {
            return _communication_layer;
        }

        public String generateURL() {
            return _url;
        }

        public IDUUIConnectionHandler getHandler() {
            return _handler;
        }
    }
//--------------------------------------------------------------------------------------------------------------------
// 已经实例化过的 和 组件 11对应！！！！！！！！！！！！！！！！！！！！！！
    private static class InstantiatedComponent implements IDUUIInstantiatedPipelineComponent {
        // 就是组件的url 组成列表
        private List<String> _urls;
        // 最大并发就是1
        private int _maximum_concurrency;
        // 组件列表
        private ConcurrentLinkedQueue<ComponentInstance> _components;
        // 组件唯一标识
        private String _uniqueComponentKey;

        // 参数
        private Map<String, String> _parameters;
        private String _sourceView;
        private String _targetView;
        // 没有包装过的组件
        private DUUIPipelineComponent _component;
        // 是否启用websocket
        private boolean _websocket;
        // websocket 最大连接数
        private int _ws_elements;

        // 三元组 获取用 getValue0() 1 2 ...

    // 参数： driver 起 始 时间
        public Triplet<IDUUIUrlAccessible, Long, Long> getComponent() {
            long mutexStart = System.nanoTime();
            // poll 获取第一个并删除  1 2 3 4 5 。。
            ComponentInstance inst = _components.poll();
            while (inst == null) {
                //阻塞 等待下一个组件
                inst = _components.poll();
            }
            long mutexEnd = System.nanoTime();
            return Triplet.with(inst, mutexStart, mutexEnd);
        }

        // 强转为 一个 容器实例
        public void addComponent(IDUUIUrlAccessible item) {
            _components.add((ComponentInstance) item);
        }

        // 构造器  传入一个组件
        public InstantiatedComponent(DUUIPipelineComponent comp) {
            _component = comp;
            _urls = comp.getUrl();
            if (_urls == null || _urls.size() == 0) {
                throw new InvalidParameterException("Missing parameter URL in the pipeline component descriptor");
            }

            _parameters = comp.getParameters();
            _targetView = comp.getTargetView();
            _sourceView = comp.getSourceView();

            _uniqueComponentKey = "";

            _maximum_concurrency = comp.getScale(1);
            _components = new ConcurrentLinkedQueue<>();
            _websocket = comp.isWebsocket();
            _ws_elements = comp.getWebsocketElements();
        }

        public DUUIPipelineComponent getPipelineComponent() {
            return _component;
        }

        public String getUniqueComponentKey() {
            return _uniqueComponentKey;
        }

        public int getScale() {
            return _maximum_concurrency;
        }

        public List<String> getUrls() {
            return _urls;
        }

        public Map<String, String> getParameters() {
            return _parameters;
        }

        public String getSourceView() {return _sourceView; }

        public String getTargetView() {return _targetView; }

        public boolean isWebsocket() {
            return _websocket;
        }
        //返回最大cas数
        public int getWebsocketElements() {
            return _ws_elements;
        }
    }

    // 最外层类的构造器
    public DUUIRemoteDriver(int timeout) {
//        初始连接是 HTTP 协议：
//
//        客户端（如 Java 程序、浏览器等）首先通过一个标准的 HTTP 请求 连接服务器。
//
//        这个请求中会包含一个 Upgrade: websocket 头部，表示希望从 HTTP 升级为 WebSocket。
//
//        这个过程叫做 协议升级（HTTP Upgrade）。
//
//        服务端响应确认后，协议升级：
//
//        如果服务端接受升级请求，它会返回一个 101 Switching Protocols 的响应，确认协议切换。
//
//        从这一步起，客户端与服务器就不再使用 HTTP，而是开始使用 WebSocket 协议进行双向通信。


        _client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(timeout)).build();

        _components = new HashMap<String, InstantiatedComponent>();
        _helper = new DUUICompressionHelper(CompressorStreamFactory.ZSTANDARD);
    }

    public DUUIRemoteDriver() {
        // 组件名 实例化组件
        _components = new HashMap<String, InstantiatedComponent>();
        // 客户端
        _client = HttpClient.newHttpClient();
        // 压缩工具 zstandard from facebook
        _helper = new DUUICompressionHelper(CompressorStreamFactory.ZSTANDARD);
    }
// 判断组件的url 存在则返回 true
    public boolean canAccept(DUUIPipelineComponent component) {
        List<String> urls = component.getUrl();
        return urls != null && urls.size() > 0;
    }

    public void shutdown() {
    }
// 初始化一个组件
    public String instantiate(DUUIPipelineComponent component, JCas jc, boolean skipVerification, AtomicBoolean shutdown) throws Exception {
       // 有用老的uuid 没有用新的
        String uuid = UUID.randomUUID().toString();
        while (_components.containsKey(uuid)) {
            uuid = UUID.randomUUID().toString();
        }
        // 实例化好的
        InstantiatedComponent comp = new InstantiatedComponent(component);

        final String uuidCopy = uuid;
        boolean added_communication_layer = false;
// 现在操纵实例化过的组件
        for (String url : comp.getUrls()) {
            if (shutdown.get()) return null;

            /**
             * @see
             * @edited
             * Dawit Terefe
             *
             * Starts the websocket connection.
             */
            // 构建组件在server 位置及请求
            if (comp.isWebsocket()) {
                String websocketUrl = url.replaceFirst("http", "ws")
                    + DUUIComposer.V1_COMPONENT_ENDPOINT_PROCESS_WEBSOCKET;
                _wsclient = new DUUIWebsocketAlt(websocketUrl, comp.getWebsocketElements());
            }
// 建立lua脚本交流层 处理好写回jcas 返回lua交流层
            IDUUICommunicationLayer layer = DUUIDockerDriver.responsiveAfterTime(url, jc, 100000, _client, (msg) -> {
                System.out.printf("[RemoteDriver][%s] %s\n", uuidCopy, msg);
            }, _luaContext, skipVerification);


            // Request to get input_output
            // {"inputs": ["de.sentence.tudarmstadt",...], "outputs": ["de.sentence.token",...]}
            // /v1/details/input_output
            if (!added_communication_layer) {
                added_communication_layer = true;
            }

            // 这里可放多个实例进去
            for (int i = 0; i < comp.getScale(); i++) {
                /**
                 * @see
                 * @edited
                 * Dawit Terefe
                 *
                 * Saves websocket client in ComponentInstance for
                 * retrieval in process_handler-function.
                 */
                comp.addComponent(new ComponentInstance(url, layer.copy(), _wsclient));
            }
            // 同样的uuid
            _components.put(uuid, comp);
            System.out.printf("[RemoteDriver][%s] Remote URL %s is online and seems to understand DUUI V1 format!\n", uuid, url);

            System.out.printf("[RemoteDriver][%s] Maximum concurrency for this endpoint %d\n", uuid, comp.getScale());
        }

        return shutdown.get() ? null : uuid;
    }

    public void printConcurrencyGraph(String uuid) {
        InstantiatedComponent component = _components.get(uuid);
        if (component == null) {
            throw new InvalidParameterException("Invalid UUID, this component has not been instantiated by the local Driver");
        }
        System.out.printf("[RemoteDriver][%s]: Maximum concurrency %d\n", uuid, component.getScale());
    }

    public TypeSystemDescription get_typesystem(String uuid) throws InterruptedException, IOException, SAXException, CompressorException, ResourceInitializationException {
        DUUIRemoteDriver.InstantiatedComponent comp = _components.get(uuid);
        if (comp == null) {
            throw new InvalidParameterException("Invalid UUID, this component has not been instantiated by the local Driver");
        }
        return IDUUIInstantiatedPipelineComponent.getTypesystem(uuid, comp);
    }

    /**
     * init reader component
     * @param uuid
     * @param filePath
     * @return
     */
    @Override
    public int initReaderComponent(String uuid, Path filePath) {
        DUUIRemoteDriver.InstantiatedComponent comp = _components.get(uuid);
        if (comp == null) {
            throw new InvalidParameterException("Invalid UUID, this component has not been instantiated by the local Driver");
        }
        return IDUUIInstantiatedPipelineReaderComponent.initComponent(comp, filePath);
    }

    public void run(String uuid, JCas aCas, DUUIPipelineDocumentPerformance perf, DUUIComposer composer) throws InterruptedException, IOException, SAXException, CompressorException, CASException {
        long mutexStart = System.nanoTime();
        InstantiatedComponent comp = _components.get(uuid);

        if (comp == null) {
            throw new InvalidParameterException("The given instantiated component uuid was not instantiated by the remote driver");
        }
        /**
         * @edtited
         * Givara Ebo, Dawit Terefe
         *
         * Added option for websocket-process-function.
         */

        if (comp.isWebsocket()) {
            IDUUIInstantiatedPipelineComponent.process_handler(aCas, comp, perf);
        } else {
            IDUUIInstantiatedPipelineComponent.process(aCas, comp, perf);
        }
    }

    public boolean destroy(String uuid) {
        _components.remove(uuid);
        return true;
    }
}
