import { ImageResponse } from "next/og";
import { getProfile } from "@/services/portfolio";

export const alt = "Portfolio";
export const size = { width: 1200, height: 630 };
export const contentType = "image/png";

/** Default social card, generated from the live profile (name + headline). */
export default async function OpenGraphImage() {
  const profile = await getProfile();
  return new ImageResponse(
    (
      <div style={{ width: "100%", height: "100%", display: "flex", flexDirection: "column", justifyContent: "center", padding: 80, background: "#0f172a", color: "#f8fafc" }}>
        <div style={{ fontSize: 28, color: "#38bdf8", marginBottom: 24 }}>Portfolio</div>
        <div style={{ fontSize: 84, fontWeight: 700, lineHeight: 1.1 }}>{profile.fullName}</div>
        <div style={{ fontSize: 38, color: "#cbd5e1", marginTop: 24, maxWidth: 980 }}>{profile.headline}</div>
      </div>
    ),
    size,
  );
}