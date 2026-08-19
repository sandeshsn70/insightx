FROM python:3.11-slim

WORKDIR /app

COPY requirements.txt .

# give pip more patience on slow connections, and retry instead of failing immediately
ENV PIP_DEFAULT_TIMEOUT=120

# installed in separate layers (small -> large) so if one step times out on a flaky
# connection, "docker-compose up --build" only has to retry that step, not redownload
# everything - xgboost's wheel is the big one (~250-300MB) and the most likely to time out
RUN pip install --no-cache-dir --retries 10 --timeout 120 fastapi==0.111.0 uvicorn==0.30.1 pydantic==2.7.4
RUN pip install --no-cache-dir --retries 10 --timeout 120 numpy==1.26.4 pandas==2.2.2
RUN pip install --no-cache-dir --retries 10 --timeout 120 scikit-learn==1.5.0
RUN pip install --no-cache-dir --retries 10 --timeout 120 xgboost==2.0.3

COPY . .

EXPOSE 8000
# shell form so $PORT gets substituted - Cloud Run injects PORT, defaults to 8000 locally
CMD exec uvicorn main:app --host 0.0.0.0 --port ${PORT:-8000}
