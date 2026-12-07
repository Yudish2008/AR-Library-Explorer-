# Stage 1: Build Linux-native JavaFX 21 + SQLite shaded JAR in pure Java/Maven
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B clean package -DskipTests

# Stage 2: Minimal Java 21 runtime with X11 & OpenGL/Mesa libraries for JavaFX 3D
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app

RUN apt-get update && apt-get install -y --no-install-recommends \
    libgtk-3-0 \
    libgl1 \
    libgl1-mesa-dri \
    libxtst6 \
    libxxf86vm1 \
    libxrender1 \
    libxi6 \
    libfreetype6 \
    fontconfig \
    xvfb \
    && rm -rf /var/lib/apt/lists/*

COPY --from=build /workspace/target/ar-library-explorer-1.0.0-SNAPSHOT.jar /app/ar-library-explorer.jar

VOLUME ["/root/.arlibrary3d"]

ENTRYPOINT ["java", "-Dprism.order=es2,sw", "-Dprism.forceGPU=true", "-jar", "/app/ar-library-explorer.jar"]
