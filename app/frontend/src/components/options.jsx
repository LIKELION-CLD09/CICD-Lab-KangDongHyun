import React from "react";
import { labels } from "../lib/domain";
export const opts = (items) =>
  items.map((v) => (
    <option key={v} value={v}>
      {labels[v]}
    </option>
  ));
