FROM node:20-bookworm-slim AS build

WORKDIR /app

COPY package*.json ./

RUN npm install --include=optional \
 && npm install lightningcss-linux-x64-gnu @tailwindcss/oxide-linux-x64-gnu --save-optional

COPY . .

RUN node -e "require('lightningcss'); console.log('lightningcss ok')"
RUN node -e "require('@tailwindcss/oxide'); console.log('oxide ok')"

RUN npm run build

FROM nginx:alpine

COPY nginx.conf /etc/nginx/nginx.conf
COPY --from=build /app/dist/front-end/browser/ /usr/share/nginx/html

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]