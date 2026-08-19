FROM node:20-alpine
WORKDIR /app
COPY package.json .
RUN npm install
COPY . .

# Next.js bakes NEXT_PUBLIC_* vars into the JS bundle at build time, not runtime -
# so the backend URL has to be passed in as a build arg, not a Cloud Run env var.
ARG NEXT_PUBLIC_API_URL
ENV NEXT_PUBLIC_API_URL=$NEXT_PUBLIC_API_URL

RUN npm run build
EXPOSE 3000
CMD ["npm", "start"]
