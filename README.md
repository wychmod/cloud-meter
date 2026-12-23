# Cloud-Meter · 微服务化云压测引擎平台

<p align="center">
  <img src="https://img.shields.io/badge/Java-17-orange?style=flat-square&logo=openjdk" alt="Java 17">
  <img src="https://img.shields.io/badge/Spring%20Boot-3.0.2-brightgreen?style=flat-square&logo=springboot" alt="Spring Boot 3">
  <img src="https://img.shields.io/badge/Spring%20Cloud-2022.0.0-6DB33F?style=flat-square&logo=spring" alt="Spring Cloud">
  <img src="https://img.shields.io/badge/Apache%20JMeter-5.5-D22128?style=flat-square&logo=apachejmeter" alt="Apache JMeter 5.5">
  <img src="https://img.shields.io/badge/Kafka-Sample%20Stream-231F20?style=flat-square&logo=apachekafka" alt="Kafka">
  <img src="https://img.shields.io/badge/MinIO-Object%20Storage-C72E49?style=flat-square&logo=minio" alt="MinIO">
</p>

**Cloud-Meter** 是基于 **Spring Cloud + Apache JMeter 5.5 + Kafka + MinIO** 构建的微服务化性能压测与测试执行引擎平台，面向测试开发团队提供项目管理、测试环境隔离、SIMPLE/JMX 双模式压测执行、实时采样采集以及测试报告持久化能力。

---

## 🏗️ 系统架构

### 1. 微服务模块拓扑

```mermaid
flowchart LR
    Client["Web / API 客户端"] --> GW["cloud-gateway<br/>统一网关 (预留)"]
    GW --> Engine["cloud-engine (:8082)<br/>压测与执行引擎"]
    GW --> Data["cloud-data<br/>报告与明细服务"]
    GW --> Account["cloud-account<br/>账号鉴权 (预留)"]

    Engine -- "OpenFeign 初始化/更新报告" --> Data
    Engine -- "JMX / 参数化文件存取" --> MinIO[("MinIO")]
    Engine -- "实时采样事件流" --> Kafka[["Kafka"]]
    Engine --> EngineDB[("MySQL · test_engine")]
    Data --> ReportDB[("MySQL · Report")]
    Engine -. "服务发现" .-> Nacos[("Nacos")]
```

### 2. 压测引擎核心执行链路（`BaseStressEngine`）

压测内核采用**模板方法模式**统一收口压测生命周期，`StressSimpleEngine` 与 `StressJmxEngine` 分别负责装配配置化计划与原生 JMX 脚本计划：

```mermaid
flowchart TB
    A["BaseStressEngine#startStressTest()"] --> B["初始化 StandardJMeterEngine"]
    B --> C["抽象方法 assembleTestPlan()<br/>(SIMPLE / JMX 子类实现)"]
    C --> D["生成 HashTree 测试计划<br/>(支持导出本地 .jmx 调试)"]
    D --> E["挂载 EngineSampleCollector"]
    E --> F["engine.run() 执行压测"]

    subgraph 压测执行与采样解耦
        F --> G["JMeter 产生 SampleEvent"]
        G --> H["EngineSampleCollector#sampleOccurred()"]
        H --> I["聚合采样指标并封装 StressSampleResultDTO"]
        I --> J["KafkaSenderServiceImpl 异步投递 Kafka"]
    end

    J --> K["清理临时资源 & 更新测试报告"]
```

---

## 📦 模块说明

| 模块 | 职责说明 | 当前状态 |
|---|---|---|
| `cloud-common` | 公共 DTO（`ReportDTO`、`StressSampleResultDTO`）、业务枚举（`TestTypeEnum`、`StressSourceTypeEnum`、`ReportStateEnum`）、统一响应 `JsonData` 与全局异常拦截 | ✅ 已实现 |
| `cloud-engine` | 核心压测引擎服务（默认端口 `8082`）：项目管理、环境管理、MinIO 文件上传、压测模块与用例管理、JMeter 5.5 引擎封装（`BaseStressEngine` / `StressSimpleEngine` / `StressJmxEngine`）、`EngineSampleCollector` + Kafka 实时采样发送、OpenFeign 报告对接 | ✅ 核心功能与引擎骨架已实现 |
| `cloud-data` | 测试报告与压测明细数据服务：基于 MyBatis-Plus 维护 `ReportDO` 与 `ReportDetailStressDO`，提供 `ReportController` 接口 | ✅ 基础服务已实现 |
| `cloud-gateway` | 微服务统一 API 网关 | 🚧 架构预留 / 开发中 |
| `cloud-account` | 账号与权限中心（父 POM 已集成 Sa-Token + Redis） | 🚧 架构预留 / 开发中 |

---

## ✨ 核心设计亮点

- **模板方法解耦压测模式**：`BaseStressEngine` 固化「引擎初始化 → 计划组装 → JMX 调试落盘 → 施压执行 → 资源清理 → 报告更新」标准流程，支持 `SIMPLE`（表单化配置生成 HashTree）与 `JMX`（上传脚本直跑）双模式扩展。
- **采样收集与落库解耦**：自定义 `EngineSampleCollector` 监听 JMeter 压测 `SampleEvent`，通过 `ResultSenderService`（Kafka 实现）异步发送采样结果，避免高频写库反压施压线程。
- **多协议与综合测试底座**：父 POM 已统一管理 JMeter（HTTP / JDBC / TCP / Java / Functions）、Rest-Assured（接口测试）、Selenium 4（UI 自动化）与 MinIO 存储依赖，便于后续横向扩展接口与 UI 自动化引擎。

---

## 🛠️ 技术栈

- **核心框架**：Java 17、Spring Boot 3.0.2、Spring Cloud 2022.0.0、Spring Cloud Alibaba（Nacos）
- **压测与测试内核**：Apache JMeter 5.5、Rest-Assured 5.3.2、Selenium 4.10
- **数据与中间件**：MySQL 8、MyBatis-Plus 3.5、Redis、Spring Kafka、MinIO 8.3
- **工具与文档**：OpenFeign、SpringDoc OpenAPI、Hutool、Fastjson2、Sa-Token

---

## 🚀 本地构建与运行

### 环境依赖
- JDK 17+、Maven 3.8+
- MySQL 8.0、Redis、Nacos、Kafka、MinIO

### 1. 修改配置文件
启动前请先替换各模块 `application.properties` 中的本地/测试环境连接信息（Nacos、MySQL、Redis、MinIO、Kafka）：

```properties
spring.cloud.nacos.discovery.server-addr=<your-nacos-host>:8848
spring.datasource.url=jdbc:mysql://<your-mysql-host>:3306/test_engine?useUnicode=true&characterEncoding=utf-8&useSSL=false&serverTimezone=Asia/Shanghai
spring.datasource.username=<your-db-user>
spring.datasource.password=<your-db-password>
spring.data.redis.host=<your-redis-host>
```

### 2. 编译与启动

```bash
# 根目录编译安装公共模块
mvn clean install -DskipTests

# 分别启动报告数据服务与压测引擎服务
# 1) 启动 cloud-data:   com.wychmod.DataApplication
# 2) 启动 cloud-engine: com.wychmod.EngineApplication (默认端口 8082)
```

---

## 🗺️ 后续演进方向

- [ ] 补全 `StressCaseServiceImpl` 中 `SIMPLE` / `JMX` 引擎工厂调度与异步执行编排
- [ ] 在 `cloud-data` 中接入 Kafka Consumer 消费采样流并做实时指标聚合（QPS / TP95 / TP99 / 错误率）
- [ ] 完善 `cloud-gateway` 路由与 `cloud-account` Sa-Token 统一鉴权
- [ ] 增加分布式多节点施压调度与容器化 Docker Compose 一键部署
