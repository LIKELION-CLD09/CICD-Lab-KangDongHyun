import React from "react";
import { api } from "../lib/api";
import { states } from "../lib/domain";
import { opts } from "../components/options";
export default function ResourceOperations({ form, id, data, go, busy, run }) {
  return (
    <form
      onSubmit={form(async (v) => {
        await api("/admin/resources/" + id + "/status", "PATCH", v);
        go("manage");
      })}
    >
      <label>
        운영 상태
        <select name="status" defaultValue={data.status}>
          {opts(states)}
        </select>
      </label>
      <button disabled={busy}>상태 저장</button>
      <button
        type="button"
        disabled={busy}
        onClick={() =>
          confirm(
            "목록에서 이 자원을 숨길까요? 기존 예약 이력은 유지됩니다.",
          ) &&
          run(async () => {
            await api("/admin/resources/" + id, "DELETE");
            go("manage");
          })
        }
      >
        비활성화
      </button>
    </form>
  );
}
