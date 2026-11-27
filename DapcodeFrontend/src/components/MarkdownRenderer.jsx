import React from 'react';
import ReactMarkdown from 'react-markdown';
import { FileCode2 } from 'lucide-react';

function PseudocodeCard({ rawText }) {
  const lines = String(rawText || '').replace(/\n$/, '').split('\n');
  return (
    <div className="my-3 overflow-hidden rounded-xl border border-[#DCDFE6] dark:border-[#424242] bg-white dark:bg-[#1E1E1E] shadow-xs">
      <div className="flex items-center justify-between border-b border-[#E6E6E6] dark:border-[#3A3A3A] bg-[#F3F4F6] dark:bg-[#2A2A2A] px-3.5 py-2">
        <div className="flex items-center space-x-2">
          <FileCode2 className="h-3.5 w-3.5 text-[#FFA116]" />
          <span className="text-[11px] font-semibold uppercase tracking-wider text-[#262626] dark:text-[#EFF1F6]">
            Mã giả (Pseudocode)
          </span>
        </div>
        <span className="rounded bg-white dark:bg-[#1E1E1E] px-1.5 py-0.5 text-[10px] font-medium text-neutral-500 dark:text-neutral-400 border border-[#E6E6E6] dark:border-[#3E3E3E]">
          {lines.length} dòng
        </span>
      </div>
      <div className="overflow-x-auto py-2.5 font-mono text-[12px] leading-6">
        {lines.map((line, idx) => (
          <div
            key={idx}
            className="flex px-3 hover:bg-[#F7F8FA] dark:hover:bg-[#262626] transition-colors"
          >
            <span className="w-7 flex-shrink-0 select-none pr-3 text-right text-[11px] text-neutral-400 dark:text-neutral-500">
              {String(idx + 1).padStart(2, '0')}
            </span>
            <span className="whitespace-pre-wrap break-words text-[#1F2937] dark:text-[#E5E7EB]">
              {line || ' '}
            </span>
          </div>
        ))}
      </div>
    </div>
  );
}

export default function MarkdownRenderer({ content }) {
  if (!content) return null;

  return (
    <div className="prose dark:prose-invert max-w-none text-neutral-700 dark:text-neutral-300 text-sm leading-relaxed space-y-3">
      <ReactMarkdown
        components={{
          h1: ({ node, ...props }) => (
            <h1 className="text-lg font-bold text-[#262626] dark:text-[#EFF1F6] tracking-tight mt-6 mb-3 border-b border-[#E6E6E6] dark:border-[#3E3E3E] pb-2" {...props} />
          ),
          h2: ({ node, ...props }) => (
            <h2 className="text-base font-semibold text-[#262626] dark:text-[#EFF1F6] tracking-tight mt-5 mb-2" {...props} />
          ),
          h3: ({ node, ...props }) => (
            <h3 className="text-sm font-semibold text-[#262626] dark:text-[#EFF1F6] mt-4 mb-1.5" {...props} />
          ),
          p: ({ node, ...props }) => (
            <p className="my-2 text-neutral-700 dark:text-neutral-300 leading-relaxed" {...props} />
          ),
          ul: ({ node, ...props }) => (
            <ul className="list-disc list-outside pl-5 space-y-1.5 my-2 text-neutral-700 dark:text-neutral-300" {...props} />
          ),
          ol: ({ node, ...props }) => (
            <ol className="list-decimal list-outside pl-5 space-y-1.5 my-2 text-neutral-700 dark:text-neutral-300" {...props} />
          ),
          li: ({ node, ...props }) => (
            <li className="text-neutral-700 dark:text-neutral-300 leading-relaxed" {...props} />
          ),
          strong: ({ node, ...props }) => (
            <strong className="font-semibold text-[#262626] dark:text-[#EFF1F6]" {...props} />
          ),
          pre: ({ node, children, ...props }) => {
            if (React.isValidElement(children)) {
              const cls = children.props?.className || '';
              if (/language-(?:pseudocode|pseudo)\b/i.test(cls)) {
                return <PseudocodeCard rawText={children.props?.children} />;
              }
            }
            return (
              <pre
                className="my-3 overflow-x-auto rounded-lg border border-[#E6E6E6] dark:border-[#3E3E3E] bg-[#F7F8FA] dark:bg-[#1A1A1A] p-3 text-xs font-mono text-neutral-800 dark:text-neutral-200"
                {...props}
              >
                {children}
              </pre>
            );
          },
          code: ({ node, className, children, ...props }) => {
            const isBlock = Boolean(className && /language-/.test(className)) || String(children).includes('\n');
            if (isBlock) {
              return (
                <code className="font-mono text-xs text-neutral-800 dark:text-neutral-200" {...props}>
                  {children}
                </code>
              );
            }
            return (
              <code
                className="rounded bg-neutral-100 dark:bg-neutral-800 px-1.5 py-0.5 font-mono text-xs font-medium text-neutral-800 dark:text-neutral-200 border border-neutral-200 dark:border-neutral-700"
                {...props}
              >
                {children}
              </code>
            );
          },
          blockquote: ({ node, ...props }) => (
            <blockquote
              className="border-l-2 border-[#FFA116] bg-white dark:bg-[#262626] px-3.5 py-2 text-neutral-700 dark:text-neutral-300 rounded-r-lg my-2.5 shadow-2xs"
              {...props}
            />
          ),
        }}
      >
        {content}
      </ReactMarkdown>
    </div>
  );
}
