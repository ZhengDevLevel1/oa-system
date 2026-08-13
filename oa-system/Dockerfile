# 通用Dockerfile - 通过构建参数指定模块
FROM openjdk:17-jdk-alpine AS build

WORKDIR /app

# 复制Maven配置文件
COPY pom.xml .
COPY oa-common/pom.xml oa-common/
COPY oa-gateway/pom.xml oa-gateway/
COPY oa-auth/pom.xml oa-auth/
COPY oa-user/pom.xml oa-user/
COPY oa-attendance/pom.xml oa-attendance/
COPY oa-approval/pom.xml oa-approval/
COPY oa-file/pom.xml oa-file/
COPY oa-notification/pom.xml oa-notification/

# 复制源代码
COPY oa-common/src oa-common/src/
COPY oa-gateway/src oa-gateway/src/
COPY oa-auth/src oa-auth/src/
COPY oa-user/src oa-user/src/
COPY oa-attendance/src oa-attendance/src/
COPY oa-approval/src oa-approval/src/
COPY oa-file/src oa-file/src/
COPY oa-notification/src oa-notification/src/

# 构建参数
ARG MODULE
RUN apk add --no-cache maven && mvn clean package -pl ${MODULE} -am -DskipTests -q

# 运行阶段
FROM openjdk:17-jdk-alpine
WORKDIR /app

ARG MODULE
ARG PORT

COPY --from=build /app/${MODULE}/target/${MODULE}.jar app.jar

EXPOSE ${PORT}

ENTRYPOINT ["java", "-jar", "app.jar", "--spring.profiles.active=prod"]