"use client";

import { useEffect, useState } from "react";

/** Ô tìm kiếm có phân trang: đợi người dùng ngừng gõ rồi mới tìm, đổi từ khóa thì về trang đầu. */
export function usePagedSearch() {
  const [text, setText] = useState("");
  const [query, setQuery] = useState("");
  const [page, setPage] = useState(0);
  useEffect(() => {
    const timer = setTimeout(() => {
      setQuery(text.trim());
      setPage(0);
    }, 300);
    return () => clearTimeout(timer);
  }, [text]);
  return { text, setText, query, page, setPage };
}
