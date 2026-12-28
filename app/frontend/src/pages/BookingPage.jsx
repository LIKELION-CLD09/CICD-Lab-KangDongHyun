import React from "react";
import { api } from "../lib/api";
import Field from "../components/Field";
import { labels, kstMinute } from "../lib/domain";
import { useState, useEffect } from "react";
export default function BookingPage({ form, id, busy, data, go }) {
  const [startTime, setStartTime] = useState("");
  const [now, setNow] = useState(Date.now);
  useEffect(() => {
    setNow(Date.now());
    const timer = setInterval(() => setNow(Date.now()), 10000);
    return () => clearInterval(timer);
  }, []);
  const startMs = Date.parse(startTime + ":00+09:00");

  return (
    <div className="grid">
      <section className="detail-card">
        <b>{labels[data.status]}</b>
        <h2>{labels[data.type]}</h2>
        <p>
          {data.location} · {data.description}
        </p>
        {data.meetingRoom
          ? data.meetingRoom.capacity +
            "명 · " +
            data.meetingRoom.amenities.join(", ")
          : Object.values(data.equipment).join(" · ")}
      </section>
      <form
        onSubmit={form(async (v) => {
          if (v.start < kstMinute(Math.ceil(Date.now() / 60000) * 60000))
            throw new Error(
              "시작 시간이 지났습니다. 현재 시각 이후로 다시 선택해 주세요.",
            );
          if (!v.purpose.trim()) throw new Error("사용 목적을 입력해 주세요.");
          const r = await api("/reservations", "POST", {
            resourceId: id,
            startAt: v.start + ":00+09:00",
            endAt: v.end + ":00+09:00",
            purpose: v.purpose,
          });
          go("detail", r.id);
        })}
      >
        <h2>예약 신청</h2>
        <Field
          label="시작 · 한국 시간"
          name="start"
          type="datetime-local"
          min={kstMinute(Math.ceil(now / 60000) * 60000)}
          value={startTime}
          onChange={(e) => setStartTime(e.target.value)}
          onInvalid={(e) =>
            e.target.setCustomValidity(
              "한국 시간 기준 현재 이후의 시작 일시를 선택해 주세요.",
            )
          }
          onInput={(e) => e.target.setCustomValidity("")}
        />
        <Field
          label="종료 · 한국 시간"
          name="end"
          type="datetime-local"
          disabled={!startTime}
          min={startTime && kstMinute(startMs + 60000)}
          max={startTime && kstMinute(startMs + 8 * 3600000)}
          onInvalid={(e) =>
            e.target.setCustomValidity(
              "종료 시간은 시작 후 1분부터 8시간 사이로 선택해 주세요.",
            )
          }
          onInput={(e) => e.target.setCustomValidity("")}
          key={startTime}
        />
        <Field label="사용 목적" name="purpose" maxLength={500} />
        <small>1회 최대 8시간 · 관리자 승인 후 이용</small>
        <button disabled={busy || data.status !== "AVAILABLE"}>
          예약 신청하기
        </button>
      </form>
    </div>
  );
}
