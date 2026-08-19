import { useState, useEffect } from "react";
import { useRouter } from "next/router";
import { uploadFile, listFiles } from "../lib/api";
import Navbar from "../components/Navbar";

export default function Home() {
  const [files, setFiles] = useState([]);
  const [uploading, setUploading] = useState(false);
  const [message, setMessage] = useState("");
  const router = useRouter();

  useEffect(() => {
    loadFiles();
  }, []);

  async function loadFiles() {
    try {
      const data = await listFiles();
      setFiles(data);
    } catch (err) {
      console.log("could not load files", err);
    }
  }

  async function handleUpload(e) {
    const file = e.target.files[0];
    if (!file) return;

    setUploading(true);
    setMessage("");
    try {
      const result = await uploadFile(file);
      setMessage(`Uploaded "${result.fileName}" - ${result.rowsProcessed} rows processed`);
      loadFiles();
    } catch (err) {
      setMessage("Upload failed. Make sure the backend is running on port 8080.");
    }
    setUploading(false);
  }

  return (
    <div>
      <Navbar />
      <main className="container">
        <h1>InsightX - AI Business Intelligence Copilot</h1>
        <p className="subtitle">Upload your business data (CSV, Excel or PDF) and let AI find the insights.</p>

        <div className="upload-box">
          <input type="file" accept=".csv,.xlsx,.xls,.pdf" onChange={handleUpload} disabled={uploading} />
          {uploading && <p className="message">Uploading and analyzing...</p>}
          {message && <p className="message">{message}</p>}
        </div>

        <h2>Uploaded Files</h2>
        <table className="file-table">
          <thead>
            <tr>
              <th>File Name</th>
              <th>Type</th>
              <th>Status</th>
            </tr>
          </thead>
          <tbody>
            {files.length === 0 && (
              <tr><td colSpan="3">No files uploaded yet.</td></tr>
            )}
            {files.map((f) => (
              <tr key={f.id}>
                <td>{f.fileName}</td>
                <td>{f.fileType}</td>
                <td>{f.status}</td>
              </tr>
            ))}
          </tbody>
        </table>

        <button className="primary-btn" onClick={() => router.push("/dashboard")}>
          Go to Dashboard →
        </button>
      </main>
    </div>
  );
}
