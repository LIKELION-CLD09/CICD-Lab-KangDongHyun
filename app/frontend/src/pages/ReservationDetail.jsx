import React from "react";
import Field from "../components/Field";
import { labels, time } from "../lib/domain";
import { api } from "../lib/api";
export default function ReservationDetail({
  data,
  user,
  admin,
  action,
  form,
  busy,
  setData,
  id,
}) {
  async function change(s, body) {
    const path = s === "cancel" ? "/reservations/" : "/admin/reservations/";
    setData(await api(path + id + "/" + s, "PATCH", body));
  }
  return (
    <section className="detail-card">
      <b>
        {labels[data.status]} {data.overdue && "· 미반납 확인"}
      </b>
      <h2>{data.resource.name}</h2>
      <p>
        {data.user.name} · {time(data.startAt)} – {time(data.endAt)}
      </p>
      <p>사용 목적 · {data.purpose}</p>
      <p>
        자원 상태 ·{" "}
        {data.resource.active ? labels[data.resource.status] : "비활성"}
      </p>
      {data.rejectionReason && <p>반려 사유 · {data.rejectionReason}</p>}
      {data.user.id === user.id &&
        ["PENDING", "APPROVED"].includes(data.status) &&
        Date.parse(data.startAt) > Date.now() &&
        action(
          "예약 취소",
          () => confirm("예약을 취소할까요?") && change("cancel"),
        )}
      {admin && data.status === "PENDING" && (
        <>
          {Date.parse(data.startAt) > Date.now() &&
            data.resource.active &&
            data.resource.status === "AVAILABLE" &&
            action("승인하기", () => change("approve"))}
          <form onSubmit={form((v) => change("reject", v))}>
            <Field label="반려 사유" name="reason" maxLength={500} />
            <button disabled={busy}>반려하기</button>
          </form>
        </>
      )}
      {admin &&
        data.status === "APPROVED" &&
        Date.parse(data.startAt) <= Date.now() && (
          <>
            {action(
              "이용·반납 완료",
              () =>
                confirm("실제 이용 또는 반납을 확인했나요?") &&
                change("complete"),
            )}
            {action(
              "노쇼 처리",
              () => confirm("미방문을 확인했나요?") && change("no-show"),
            )}
          </>
        )}
    </section>
  );
}
