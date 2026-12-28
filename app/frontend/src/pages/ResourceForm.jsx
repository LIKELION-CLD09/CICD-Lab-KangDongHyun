import React from "react";
import { api } from "../lib/api";
import Field from "../components/Field";
import { types } from "../lib/domain";
import { opts } from "../components/options";
export default function ResourceForm({
  form,
  route,
  type,
  setType,
  data,
  id,
  go,
  busy,
}) {
  return (
    <form
      onSubmit={form(async (v) => {
        const { name, location, description } = v;
        const body = { name, location, description };
        if (route === "create") body.type = type;
        if (type === "MEETING_ROOM")
          body.meetingRoom = {
            capacity: Number(v.capacity),
            amenities: v.amenities
              .split(",")
              .map((x) => x.trim())
              .filter(Boolean),
          };
        else
          body.equipment = {
            category: v.category,
            modelName: v.modelName,
            managementNumber: v.managementNumber,
          };
        await api(
          "/admin/resources" + (data ? "/" + id : ""),
          data ? "PUT" : "POST",
          body,
        );
        go("manage");
      })}
    >
      <label>
        유형
        <select
          value={type}
          disabled={!!data}
          onChange={(e) => setType(e.target.value)}
        >
          {opts(types)}
        </select>
      </label>
      {[
        ["name", "이름"],
        ["location", "위치"],
        ["description", "설명"],
      ].map(([k, l]) => (
        <Field key={k} label={l} name={k} defaultValue={data?.[k]} />
      ))}
      {type === "MEETING_ROOM" ? (
        <>
          <Field
            name="capacity"
            label="수용 인원"
            type="number"
            min="1"
            defaultValue={data?.meetingRoom?.capacity}
          />
          <Field
            name="amenities"
            label="비품 (쉼표로 구분)"
            required={false}
            defaultValue={data?.meetingRoom?.amenities.join(", ")}
          />
        </>
      ) : (
        [
          ["category", "분류"],
          ["modelName", "모델명"],
          ["managementNumber", "관리 번호"],
        ].map(([k, l]) => (
          <Field
            key={k}
            name={k}
            label={l}
            defaultValue={data?.equipment?.[k]}
          />
        ))
      )}
      <button disabled={busy}>저장</button>
    </form>
  );
}
