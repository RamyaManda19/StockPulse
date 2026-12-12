# Stage 1: Build WAR with Maven and Java 21
FROM maven:3.9.9-eclipse-temurin-21 AS builder

WORKDIR /app
COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B clean package

# Stage 2: Run on Apache Tomcat 10.1 with Java 21
FROM tomcat:10.1-jdk21-temurin

# Remove default Tomcat webapps to keep the image clean
RUN rm -rf /usr/local/tomcat/webapps/*

# Deploy StockPulse as ROOT.war so it serves at /
COPY --from=builder /app/target/StockPulse.war /usr/local/tomcat/webapps/ROOT.war

ENV PORT=8080
EXPOSE 8080

# Configure Tomcat HTTP Connector port dynamically from Render/host PORT and run catalina.sh
CMD ["sh", "-c", "sed -i \"s/port=\\\"8080\\\"/port=\\\"${PORT:-8080}\\\"/g\" /usr/local/tomcat/conf/server.xml && exec catalina.sh run"]
