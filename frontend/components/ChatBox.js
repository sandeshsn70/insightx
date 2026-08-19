import { useState } from "react";
import { askQuestion } from "../lib/api";

export default function ChatBox() {
  const [sessionId] = useState(() => "session_" + Math.random().toString(36).slice(2));
  const [question, setQuestion] = useState("");
  const [messages, setMessages] = useState([]);
  const [loading, setLoading] = useState(false);

  async function handleAsk() {
    if (!question.trim()) return;
    const q = question;
    setQuestion("");
    setMessages((prev) => [...prev, { role: "user", text: q }]);
    setLoading(true);

    try {
      const res = await askQuestion(q, sessionId);
      setMessages((prev) => [...prev, { role: "ai", text: res.answer, type: res.type }]);
    } catch (err) {
      setMessages((prev) => [...prev, { role: "ai", text: "Something went wrong. Is the backend running?" }]);
    }
    setLoading(false);
  }

  function handleKeyDown(e) {
    if (e.key === "Enter") handleAsk();
  }

  return (
    <div className="chat-box">
      <div className="chat-messages">
        {messages.length === 0 && (
          <p className="chat-hint">
            Try: "Why did sales drop this month?" or "What will next month's sales be?"
          </p>
        )}
        {messages.map((m, i) => (
          <div key={i} className={`chat-bubble ${m.role}`}>
            {m.text}
          </div>
        ))}
        {loading && <div className="chat-bubble ai">Thinking...</div>}
      </div>

      <div className="chat-input-row">
        <input
          type="text"
          placeholder="Ask a question about your business data..."
          value={question}
          onChange={(e) => setQuestion(e.target.value)}
          onKeyDown={handleKeyDown}
        />
        <button onClick={handleAsk} disabled={loading}>Ask</button>
      </div>
    </div>
  );
}
