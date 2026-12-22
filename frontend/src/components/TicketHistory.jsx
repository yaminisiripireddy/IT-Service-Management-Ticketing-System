import { useEffect, useState } from "react";
import api from "../services/api";

const SLA_HOURS = { CRITICAL: 4, HIGH: 8, MEDIUM: 24, LOW: 72 };

function TicketHistory({ ticket }) {
  const due = new Date(
    new Date(ticket.createdAt).getTime() + SLA_HOURS[ticket.priority] * 3600000
  );
  const active = ["OPEN", "IN_PROGRESS"].includes(ticket.status);
  const [entries, setEntries] = useState([]);
  const [error, setError] = useState("");

  // Reloads whenever the ticket on the page changes.
  useEffect(() => {
    api
      .get(`/tickets/${ticket.id}/history`)
      .then((response) => {
        setEntries(response.data);
        setError("");
      })
      .catch(() => setError("Unable to load history. Refresh the page to try again."));
  }, [ticket]);

  return (
    <section className="ticket-details-card history-card">
      <h2>History</h2>
      {active && (
        <p className={due < new Date() ? "sla overdue" : "sla"}>
          {due < new Date() ? "Overdue since " : "Due by "}
          {due.toLocaleString("en-IN")}
        </p>
      )}
      {error && <p>{error}</p>}
      {!error && entries.length === 0 && <p>No changes recorded yet.</p>}
      <ol className="history-list">
        {entries.map((entry) => (
          <li key={entry.id}>
            <strong>{entry.actorName}</strong>
            <span>{entry.action.replaceAll("_", " ")}</span>
            <time>{new Date(entry.createdAt).toLocaleString("en-IN")}</time>
          </li>
        ))}
      </ol>
    </section>
  );
}

export default TicketHistory;
