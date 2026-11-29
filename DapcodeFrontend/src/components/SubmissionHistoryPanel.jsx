import React, { useState } from 'react';
import {
  Clock,
  Cpu,
  Code2,
  ChevronDown,
  ChevronRight,
  RefreshCw,
  Loader2,
  Copy,
  Check,
  ArrowUpRight,
  Lock,
} from 'lucide-react';

const LANGUAGE_LABELS = {
  71: 'Python 3',
  62: 'Java',
  54: 'C++ 17',
};

const STATUS_META = {
  ACCEPTED: { label: 'Accepted', cls: 'text-[#2CBB5D] bg-[#2CBB5D]/10 border-[#2CBB5D]/30' },
  WRONG_ANSWER: { label: 'Wrong Answer', cls: 'text-[#EF4743] bg-[#EF4743]/10 border-[#EF4743]/30' },
  TIME_LIMIT_EXCEEDED: { label: 'Time Limit Exceeded', cls: 'text-[#FFA116] bg-[#FFA116]/10 border-[#FFA116]/30' },
  COMPILATION_ERROR: { label: 'Compile Error', cls: 'text-[#FFA116] bg-[#FFA116]/10 border-[#FFA116]/30' },
  RUNTIME_ERROR_NZEC: { label: 'Runtime Error', cls: 'text-[#EF4743] bg-[#EF4743]/10 border-[#EF4743]/30' },
  PENDING: { label: 'Pending', cls: 'text-neutral-500 bg-neutral-500/10 border-neutral-400/30' },
};

function formatDateTime(iso) {
  if (!iso) return '—';
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return '—';
  return d.toLocaleString('vi-VN', {
    hour: '2-digit',
    minute: '2-digit',
    day: '2-digit',
    month: '2-digit',
  });
}

export default function SubmissionHistoryPanel({
  user,
  submissions = [],
  isLoading,
  error,
  onRefresh,
  onOpenAuth,
  onLoadToEditor,
}) {
  const [expandedId, setExpandedId] = useState(null);
  const [copiedId, setCopiedId] = useState(null);

  if (!user) {
    return (
      <div className="rounded-xl border border-[#E6E6E6] dark:border-[#3E3E3E] bg-[#F7F8FA] dark:bg-[#333333] p-5 text-center space-y-3">
        <Lock className="h-5 w-5 mx-auto text-neutral-400" />
        <p className="text-xs text-neutral-600 dark:text-neutral-300">
          Đăng nhập để lưu và xem lại toàn bộ lịch sử nộp bài của bạn.
        </p>
        <button
          type="button"
          onClick={onOpenAuth}
          className="rounded-lg bg-[#262626] dark:bg-[#EFF1F6] px-3.5 py-1.5 text-xs font-medium text-white dark:text-[#262626] cursor-pointer"
        >
          Đăng nhập ngay
        </button>
      </div>
    );
  }

  const handleCopy = (e, sub) => {
    e.stopPropagation();
    navigator.clipboard?.writeText(sub.sourceCode || '');
    setCopiedId(sub.id);
    setTimeout(() => setCopiedId(null), 1500);
  };

  return (
    <div className="space-y-3">
      <div className="flex items-center justify-between">
        <span className="text-xs font-medium text-neutral-600 dark:text-neutral-400">
          Lịch sử nộp bài ({submissions.length})
        </span>
        <button
          type="button"
          disabled={isLoading}
          onClick={onRefresh}
          className="flex items-center space-x-1 rounded-md px-2 py-1 text-[11px] text-neutral-500 hover:bg-[#F0F0F0] dark:hover:bg-[#333333] disabled:opacity-50 cursor-pointer"
        >
          <RefreshCw className={`h-3 w-3 ${isLoading ? 'animate-spin' : ''}`} />
          <span>Làm mới</span>
        </button>
      </div>

      {error && (
        <div className="rounded-lg border border-[#FECACA] dark:border-[#991B1B]/40 bg-[#FDEDED] dark:bg-[#7F1D1D]/20 p-3 text-xs text-[#EF4743]">
          {error}
        </div>
      )}

      {isLoading && submissions.length === 0 ? (
        <div className="flex items-center justify-center py-8 text-xs text-neutral-500 space-x-2">
          <Loader2 className="h-4 w-4 animate-spin" />
          <span>Đang tải lịch sử nộp...</span>
        </div>
      ) : submissions.length === 0 ? (
        <div className="rounded-lg border border-[#E6E6E6] dark:border-[#3E3E3E] bg-[#F7F8FA] dark:bg-[#333333] p-4 text-xs text-neutral-500 dark:text-neutral-400">
          Chưa có lượt nộp bài nào được ghi nhận cho bài toán này.
        </div>
      ) : (
        <div className="space-y-2">
          {submissions.map((sub) => {
            const statusKey = (sub.status || '').toUpperCase();
            const meta = STATUS_META[statusKey] || {
              label: sub.status || 'Unknown',
              cls: 'text-neutral-600 bg-neutral-100 border-neutral-300 dark:text-neutral-300 dark:bg-neutral-800 dark:border-neutral-600',
            };
            const isOpen = expandedId === sub.id;
            const runtimeText = sub.totalRuntimeMs != null ? `${Math.round(sub.totalRuntimeMs)} ms` : '—';
            const memText = sub.maxMemoryKb ? `${(sub.maxMemoryKb / 1024).toFixed(1)} MB` : '—';

            return (
              <div
                key={sub.id}
                className="rounded-xl border border-[#E6E6E6] dark:border-[#3E3E3E] bg-[#FFFFFF] dark:bg-[#242424] overflow-hidden"
              >
                <button
                  type="button"
                  onClick={() => setExpandedId(isOpen ? null : sub.id)}
                  className="w-full flex items-center justify-between px-3 py-2.5 text-left hover:bg-[#F7F8FA] dark:hover:bg-[#303030] transition-colors cursor-pointer"
                >
                  <div className="flex items-center space-x-2 min-w-0">
                    {isOpen ? (
                      <ChevronDown className="h-3.5 w-3.5 text-neutral-400 flex-shrink-0" />
                    ) : (
                      <ChevronRight className="h-3.5 w-3.5 text-neutral-400 flex-shrink-0" />
                    )}
                    <span className={`rounded-md border px-2 py-0.5 text-[11px] font-semibold ${meta.cls}`}>
                      {meta.label}
                    </span>
                    <span className="inline-flex items-center space-x-1 rounded bg-[#F0F0F0] dark:bg-[#333333] px-1.5 py-0.5 text-[10px] font-medium text-neutral-600 dark:text-neutral-300">
                      <Code2 className="h-3 w-3" />
                      <span>{LANGUAGE_LABELS[sub.languageId] || `Lang #${sub.languageId}`}</span>
                    </span>
                  </div>

                  <div className="flex items-center space-x-2.5 text-[11px] text-neutral-500 dark:text-neutral-400 flex-shrink-0">
                    <span className="inline-flex items-center space-x-0.5" title="Thời gian chạy">
                      <Clock className="h-3 w-3" />
                      <span>{runtimeText}</span>
                    </span>
                    <span className="hidden sm:inline-flex items-center space-x-0.5" title="Bộ nhớ">
                      <Cpu className="h-3 w-3" />
                      <span>{memText}</span>
                    </span>
                    <span className="text-[10px] text-neutral-400">{formatDateTime(sub.createdAt)}</span>
                  </div>
                </button>

                {isOpen && (
                  <div className="border-t border-[#E6E6E6] dark:border-[#3E3E3E] bg-[#F7F8FA] dark:bg-[#1A1A1A] p-3 space-y-2">
                    <div className="flex items-center justify-between">
                      <span className="text-[11px] font-medium text-neutral-500 dark:text-neutral-400">
                        Mã nguồn đã nộp
                      </span>
                      <div className="flex items-center space-x-1.5">
                        <button
                          type="button"
                          onClick={(e) => handleCopy(e, sub)}
                          className="inline-flex items-center space-x-1 rounded-md border border-[#E6E6E6] dark:border-[#3E3E3E] bg-white dark:bg-[#282828] px-2 py-1 text-[11px] text-neutral-600 dark:text-neutral-300 hover:bg-[#F0F0F0] dark:hover:bg-[#333333] cursor-pointer"
                        >
                          {copiedId === sub.id ? (
                            <Check className="h-3 w-3 text-[#2CBB5D]" />
                          ) : (
                            <Copy className="h-3 w-3" />
                          )}
                          <span>{copiedId === sub.id ? 'Đã copy' : 'Copy'}</span>
                        </button>
                        <button
                          type="button"
                          onClick={() => onLoadToEditor(sub)}
                          className="inline-flex items-center space-x-1 rounded-md bg-[#262626] dark:bg-[#EFF1F6] px-2.5 py-1 text-[11px] font-medium text-white dark:text-[#262626] hover:opacity-90 cursor-pointer"
                        >
                          <ArrowUpRight className="h-3 w-3" />
                          <span>Nạp vào Editor</span>
                        </button>
                      </div>
                    </div>
                    <pre className="max-h-64 overflow-auto rounded-lg border border-[#E6E6E6] dark:border-[#3E3E3E] bg-white dark:bg-[#242424] p-3 font-mono text-[11px] leading-5 text-neutral-800 dark:text-neutral-200 whitespace-pre">
                      {sub.sourceCode || ''}
                    </pre>
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
