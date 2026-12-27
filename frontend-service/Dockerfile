
# Build stage
FROM node:20-alpine AS build

WORKDIR /app

COPY package.json package-lock.json ./
RUN npm ci

COPY . .
RUN npm run build

# Runtime stage
FROM nginx:stable-alpine3.24

# Update Alpine system packages
RUN apk upgrade --no-cache

ENV AUTH_SERVICE_URL=http://auth-service:8081
ENV NOTIFICATION_SERVICE_URL=http://outbox-notification-service:8082
ENV LEDGER_SERVICE_URL=http://account-ledger-service:8083
ENV LOAN_SERVICE_URL=http://micro-loan-service:8084

COPY nginx.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /app/dist /usr/share/nginx/html

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]
