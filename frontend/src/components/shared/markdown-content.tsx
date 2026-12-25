import ReactMarkdown from "react-markdown";
import remarkGfm from "remark-gfm";
import { cn } from "@/lib/utils";

/**
 * Renders admin-authored Markdown. Raw HTML is not rendered (react-markdown's
 * default), which prevents stored XSS (SYSTEM_ARCHITECTURE.md §8, item 9).
 */
export function MarkdownContent({ markdown, className }: { markdown: string; className?: string }) {
  return (
    <div className={cn("prose-portfolio", className)}>
      <ReactMarkdown
        remarkPlugins={[remarkGfm]}
        components={{
          a: ({ href, children }) => {
            const external = href?.startsWith("http");
            return (
              <a href={href} {...(external ? { target: "_blank", rel: "noopener noreferrer" } : {})}>
                {children}
              </a>
            );
          },
          // Demote headings so the page keeps a single h1
          h1: ({ children }) => <h2>{children}</h2>,
        }}
      >
        {markdown}
      </ReactMarkdown>
    </div>
  );
}
