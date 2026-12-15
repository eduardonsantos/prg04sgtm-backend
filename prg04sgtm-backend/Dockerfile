# ============================================================
# Estágio 1: build
# ============================================================
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /build

# Copia primeiro apenas o pom.xml para que a camada de download
# de dependências seja reaproveitada do cache enquanto o pom não mudar.
COPY pom.xml ./
RUN mvn -B -q dependency:go-offline

# Depois copia o código-fonte e empacota (testes são executados no CI, não no build da imagem).
COPY src ./src
RUN mvn -B -DskipTests clean package

# ============================================================
# Estágio 2: runtime
# ============================================================
FROM eclipse-temurin:21-jre-alpine

ENV TZ=America/Bahia
ENV JAVA_TOOL_OPTIONS="-Xmx300m -XX:MaxMetaspaceSize=128m -XX:+UseSerialGC -Duser.timezone=America/Bahia"

# Usuário/grupo sem privilégios.
RUN addgroup -S app && adduser -S -G app app

WORKDIR /app

# Copia somente o jar executável gerado no estágio de build.
# O padrão *.jar não casa com o *.jar.original produzido pelo Spring Boot.
COPY --from=build --chown=app:app /build/target/*.jar /app/app.jar

USER app

EXPOSE 8080

ENTRYPOINT ["java","-jar","/app/app.jar"]
