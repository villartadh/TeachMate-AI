import type { Metadata, Viewport } from "next";
import type { ReactNode } from "react";
import { Geist, Geist_Mono } from "next/font/google";
import "./globals.css";

const geistSans = Geist({
  variable: "--font-geist-sans",
  subsets: ["latin"],
});

const geistMono = Geist_Mono({
  variable: "--font-geist-mono",
  subsets: ["latin"],
});

export const metadata: Metadata = {
  title: "TeachMate AI",
  description: "Teacher workspace for lesson plans, assessments, worksheets, reviewers and rubrics.",
  manifest: "/manifest.webmanifest",
  icons: {apple: "/icons/teachmate-192.png"},
  appleWebApp: {capable:true,title:"TeachMate",statusBarStyle:"default"},
};

export const viewport: Viewport = {width:"device-width",initialScale:1,themeColor:"#1d4ed8",viewportFit:"cover"};

export default function RootLayout({
  children,
}: Readonly<{
  children: ReactNode;
}>) {
  return (
    <html
      lang="en"
      className={`${geistSans.variable} ${geistMono.variable} h-full antialiased`}
    >
      <body className="min-h-full flex flex-col">{children}</body>
    </html>
  );
}
