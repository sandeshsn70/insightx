import Link from "next/link";

export default function Navbar() {
  return (
    <nav className="navbar">
      <Link href="/"><span className="logo">InsightX</span></Link>
      <div className="nav-links">
        <Link href="/">Upload</Link>
        <Link href="/dashboard">Dashboard</Link>
      </div>
    </nav>
  );
}
