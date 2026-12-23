FROM openjdk:25-ea-oracle

ENV TZ=America/Sao_Paulo
RUN ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone

WORKDIR /app

COPY target/sistema-fl-informatica.jar /app/sistema-fl-informatica.jar

EXPOSE 8080

CMD ["java", "-jar", "/app/sistema-fl-informatica.jar"]