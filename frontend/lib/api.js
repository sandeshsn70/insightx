import axios from "axios";

const API_URL = process.env.NEXT_PUBLIC_API_URL || "http://localhost:8080";

export const api = axios.create({
  baseURL: API_URL,
});

export async function uploadFile(file) {
  const formData = new FormData();
  formData.append("file", file);
  const res = await api.post("/api/files/upload", formData, {
    headers: { "Content-Type": "multipart/form-data" },
  });
  return res.data;
}

export async function listFiles() {
  const res = await api.get("/api/files");
  return res.data;
}

export async function getDashboardSummary() {
  const res = await api.get("/api/dashboard/summary");
  return res.data;
}

export async function askQuestion(question, sessionId) {
  const res = await api.post("/api/chat/ask", { question, sessionId });
  return res.data;
}

export async function getChatHistory(sessionId) {
  const res = await api.get("/api/chat/history", { params: { sessionId } });
  return res.data;
}

export async function getForecast(periods = 3) {
  const res = await api.get("/api/forecast", { params: { periods } });
  return res.data;
}
