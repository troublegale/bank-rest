FROM gradle:8-jdk17 AS build
WORKDIR /home/gradle/project

ENV GRADLE_USER_HOME=/home/gradle/.gradle

COPY settings.gradle.kts build.gradle.kts gradle.properties ./
COPY gradle ./gradle

RUN --mount=type=cache,target=/home/gradle/.gradle gradle --no-daemon help

COPY src ./src

RUN --mount=type=cache,target=/home/gradle/.gradle gradle --no-daemon -x test war

RUN bash -lc 'WAR="$(ls -1 build/libs/*.war | head -n 1)"; cp "$WAR" /tmp/bankcards.war'



FROM quay.io/wildfly/wildfly

USER root
RUN /opt/jboss/wildfly/bin/add-user.sh -u wildfly -p wildfly! --silent

COPY standalone.xml /opt/jboss/wildfly/standalone/configuration/
COPY --from=build /tmp/bankcards.war /opt/jboss/wildfly/standalone/deployments/bankcards.war
COPY certs/bank.keystore /opt/jboss/wildfly/standalone/configuration/
COPY certs/truststore.jks /opt/jboss/wildfly/standalone/configuration/

RUN chown jboss:jboss \
    /opt/jboss/wildfly/standalone/configuration/bank.keystore \
    /opt/jboss/wildfly/standalone/configuration/truststore.jks \
    /opt/jboss/wildfly/standalone/deployments/bankcards.war

USER jboss

ENTRYPOINT exec /opt/jboss/wildfly/bin/standalone.sh -b 0.0.0.0 -bmanagement 0.0.0.0 \
  -Djavax.net.ssl.trustStore=/opt/jboss/wildfly/standalone/configuration/truststore.jks \
  -Djavax.net.ssl.trustStorePassword=changeit
