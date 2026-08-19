import { useEffect, useState } from "react";
import Navbar from "../components/Navbar";
import RevenueChart from "../components/RevenueChart";
import TopProductsChart from "../components/TopProductsChart";
import ChatBox from "../components/ChatBox";
import { getDashboardSummary } from "../lib/api";

export default function Dashboard() {
  const [summary, setSummary] = useState(null);

  useEffect(() => {
    getDashboardSummary()
      .then(setSummary)
      .catch((err) => console.log("dashboard load failed", err));
  }, []);

  return (
    <div>
      <Navbar />
      <main className="container">
        <h1>Dashboard</h1>
        <p className="subtitle">Your business, summarized.</p>

        {summary && (
          <div className="stats-row">
            <div className="stat-card">
              <p className="stat-label">Total Revenue</p>
              <p className="stat-value">
                ₹{Number(summary.totalRevenue || 0).toLocaleString()}
              </p>
            </div>
            <div className="stat-card">
              <p className="stat-label">Month over Month</p>
              <p className={`stat-value ${summary.monthOverMonthGrowth < 0 ? "negative" : "positive"}`}>
                {summary.monthOverMonthGrowth > 0 ? "+" : ""}{summary.monthOverMonthGrowth}%
              </p>
            </div>
          </div>
        )}

        <div className="charts-row">
          <RevenueChart data={summary?.monthlyTrend} />
          <TopProductsChart data={summary?.topProducts} />
        </div>

        <h2>Ask InsightX AI</h2>
        <ChatBox />
      </main>
    </div>
  );
}
