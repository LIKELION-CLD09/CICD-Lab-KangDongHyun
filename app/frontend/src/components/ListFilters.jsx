import React from "react";
import Field from "../components/Field";
import { types, states, labels } from "../lib/domain";
import { opts } from "./options";
export default function ListFilters({
  form,
  resourceList,
  type,
  setType,
  setQuery,
  setPage,
  route,
  nav,
}) {
  return (
    <>
      <form
        className="filters"
        onSubmit={form((v) => {
          const q = new URLSearchParams();
          for (const [k, val] of Object.entries(v))
            if (val)
              q.set(k, ["from", "to"].includes(k) ? val + ":00+09:00" : val);
          setQuery(q.toString());
          setPage(0);
        })}
      >
        {resourceList ? (
          <>
            <Field required={false} label="이름 또는 위치" name="keyword" />
            <label>
              유형
              <select
                name="type"
                defaultValue=""
                onChange={(e) => setType(e.target.value)}
              >
                <option value="">전체</option>
                {opts(types)}
              </select>
            </label>
            <Field
              label="최소 인원"
              name="minCapacity"
              type="number"
              min="1"
              required={false}
              disabled={type === "EQUIPMENT"}
            />
          </>
        ) : (
          <>
            <Field
              label="조회 시작"
              name="from"
              type="datetime-local"
              required={false}
            />
            <Field
              label="조회 종료"
              name="to"
              type="datetime-local"
              required={false}
            />
            <Field
              label="자원 ID"
              name="resourceId"
              type="number"
              min="1"
              required={false}
            />
          </>
        )}
        <label>
          상태
          <select name="status">
            <option value="">전체</option>
            {opts(resourceList ? states : Object.keys(labels).slice(3, 9))}
          </select>
        </label>
        <button>검색</button>
      </form>
      {route === "manage" && nav("+ 자원 등록", "create")}
    </>
  );
}
