import React from "react";
import { labels, time } from "../lib/domain";
export default function ResultList({ route, list, data, page, setPage, go }) {
  function rows() {
    return data?.content.map((v) => (
      <button
        className="row"
        key={v.id}
        onClick={() =>
          go(v.resource ? "detail" : route === "manage" ? "edit" : "book", v.id)
        }
      >
        <strong>{v.resource?.name || v.name}</strong>
        <span>
          {v.startAt
            ? (route === "queue" ? v.user.name + " · " : "") +
              time(v.startAt) +
              " – " +
              time(v.endAt)
            : labels[v.type] + " · " + v.location}
        </span>
        <b>
          {labels[v.status]}
          {v.overdue ? " · 미반납 확인" : ""}
        </b>
      </button>
    ));
  }
  return (
    <section>
      {rows()}
      {data?.content.length === 0 && "표시할 항목이 없습니다."}
      {list && data && (
        <footer>
          <button disabled={!page} onClick={() => setPage(page - 1)}>
            이전
          </button>{" "}
          {page + 1} / {Math.max(1, data.totalPages)}{" "}
          <button
            disabled={page + 1 >= data.totalPages}
            onClick={() => setPage(page + 1)}
          >
            다음
          </button>
        </footer>
      )}
    </section>
  );
}
