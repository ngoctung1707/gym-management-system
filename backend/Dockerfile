FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src/main ./src/main
# Kiểm thử chạy riêng bằng ./mvnw verify, không chạy khi đóng ảnh.
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package -Dmaven.test.skip=true

FROM eclipse-temurin:21-jre
WORKDIR /app
# Volume mới lấy quyền sở hữu của thư mục này, nên người dùng gym ghi được vào kho tệp.
RUN useradd --system --no-create-home gym && mkdir -p /data/files && chown gym /data/files
COPY --from=build /app/target/backend-*.jar app.jar
USER gym
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
