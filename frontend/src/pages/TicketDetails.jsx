import { useEffect, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import axios from "axios";
import TicketHistory from "../components/TicketHistory";

function TicketDetails() {
  const { id } = useParams();
  const navigate = useNavigate();

  const token = sessionStorage.getItem("token");
  const role = sessionStorage.getItem("role");
  const currentUserId = Number(sessionStorage.getItem("userId"));

  const [ticket, setTicket] = useState(null);
  const [comments, setComments] = useState([]);
  const [agents, setAgents] = useState([]);

  const [comment, setComment] = useState("");

  // Management form values
  const [status, setStatus] = useState("");
  const [priority, setPriority] = useState("");
  const [assignedTo, setAssignedTo] = useState("");

  // Original management values
  const [originalStatus, setOriginalStatus] = useState("");
  const [originalPriority, setOriginalPriority] = useState("");
  const [originalAssignedTo, setOriginalAssignedTo] = useState("");

  // Employee edit form
  const [editMode, setEditMode] = useState(false);

  const [editForm, setEditForm] = useState({
    title: "",
    description: "",
    priority: "MEDIUM",
  });

  const [loading, setLoading] = useState(true);
  const [commentLoading, setCommentLoading] = useState(false);
  const [actionLoading, setActionLoading] = useState(false);
  const [editLoading, setEditLoading] = useState(false);

  const [error, setError] = useState("");
  const [actionMessage, setActionMessage] = useState("");

  // =========================================================
  // ROLE PERMISSIONS
  // =========================================================

  const isAdmin = role === "ADMIN";

  const isSupportAgent = role === "SUPPORT_AGENT";

  const isEmployee = role === "EMPLOYEE";

  // Employee can edit only their own ticket.
  const canEdit =
    isEmployee &&
    ticket &&
    ticket.createdById === currentUserId;

  // Support Agent can manage only their assigned ticket.
  const canWork =
    isSupportAgent || isAdmin;

  // ONLY ADMIN can assign support agents.
  const canAssign =
    isAdmin;

  // Employee and Admin can change priority.
  const canChangePriority =
    isAdmin ||
    (
      isEmployee &&
      ticket &&
      ticket.createdById === currentUserId
    );

  // Support Agent can close assigned RESOLVED ticket.
  // Admin can also close a resolved ticket.
  const canClose =
    ticket &&
    ticket.status === "RESOLVED" &&
    (
      isAdmin ||
      (
        isSupportAgent &&
        ticket.assignedToId === currentUserId
      )
    );

  // =========================================================
  // LOAD TICKET
  // =========================================================

  const loadTicket = async () => {
    try {
      const response = await axios.get(
        `http://localhost:8080/api/tickets/${id}`,
        {
          headers: {
            Authorization: `Bearer ${token}`,
          },
        }
      );

      const data = response.data;

      setTicket(data);

      setStatus(data.status);
      setOriginalStatus(data.status);

      setPriority(data.priority);
      setOriginalPriority(data.priority);

      setAssignedTo(
        data.assignedToId || ""
      );

      setOriginalAssignedTo(
        data.assignedToId || ""
      );

      setEditForm({
        title: data.title || "",
        description: data.description || "",
        priority: data.priority || "MEDIUM",
      });

    } catch (err) {
      console.error(err);

      setError(
        err.response?.data?.message ||
        "Unable to load ticket."
      );
    }
  };

  // =========================================================
  // LOAD COMMENTS
  // =========================================================

  const loadComments = async () => {
    try {
      const response = await axios.get(
        `http://localhost:8080/api/tickets/${id}/comments`,
        {
          headers: {
            Authorization: `Bearer ${token}`,
          },
        }
      );

      setComments(response.data);

    } catch (err) {
      console.error(err);
    }
  };

  // =========================================================
  // LOAD AGENTS
  //
  // ONLY ADMIN
  // =========================================================

  const loadAgents = async () => {

    if (!isAdmin) {
      return;
    }

    try {
      const response = await axios.get(
        "http://localhost:8080/api/users/agents",
        {
          headers: {
            Authorization: `Bearer ${token}`,
          },
        }
      );

      setAgents(response.data);

    } catch (err) {
      console.error(err);
    }
  };

  // =========================================================
  // LOAD PAGE
  // =========================================================

  useEffect(() => {

    const loadData = async () => {

      setLoading(true);
      setError("");

      await loadTicket();
      await loadComments();
      await loadAgents();

      setLoading(false);
    };

    loadData();

  }, [id]);

  // =========================================================
  // FORMAT DATE
  // =========================================================

  const formatDate = (date) => {

    if (!date) {
      return "-";
    }

    return new Date(date).toLocaleString(
      "en-IN",
      {
        day: "2-digit",
        month: "short",
        year: "numeric",
        hour: "2-digit",
        minute: "2-digit",
      }
    );
  };

  // =========================================================
  // START EMPLOYEE EDIT
  // =========================================================

  const handleStartEdit = () => {

    setEditForm({
      title: ticket.title || "",
      description: ticket.description || "",
      priority: ticket.priority || "MEDIUM",
    });

    setActionMessage("");
    setEditMode(true);
  };

  // =========================================================
  // CANCEL EMPLOYEE EDIT
  // =========================================================

  const handleCancelEdit = () => {

    setEditForm({
      title: ticket.title || "",
      description: ticket.description || "",
      priority: ticket.priority || "MEDIUM",
    });

    setEditMode(false);
    setActionMessage("");
  };

  // =========================================================
  // EMPLOYEE EDIT CHANGE
  // =========================================================

  const handleEditChange = (event) => {

    const { name, value } = event.target;

    setEditForm((previous) => ({
      ...previous,
      [name]: value,
    }));
  };

  // =========================================================
  // SAVE EMPLOYEE EDIT
  // =========================================================

  const handleSaveEdit = async (event) => {

    event.preventDefault();

    if (!editForm.title.trim()) {

      setActionMessage(
        "Ticket title cannot be empty."
      );

      return;
    }

    if (!editForm.description.trim()) {

      setActionMessage(
        "Ticket description cannot be empty."
      );

      return;
    }

    try {

      setEditLoading(true);
      setActionMessage("");

      const response = await axios.put(
        `http://localhost:8080/api/tickets/${id}`,
        {
          title: editForm.title.trim(),
          description: editForm.description.trim(),
          priority: editForm.priority,
        },
        {
          headers: {
            Authorization: `Bearer ${token}`,
          },
        }
      );

      const updatedTicket = response.data;

      setTicket(updatedTicket);

      setStatus(updatedTicket.status);
      setOriginalStatus(updatedTicket.status);

      setPriority(updatedTicket.priority);
      setOriginalPriority(updatedTicket.priority);

      setAssignedTo(
        updatedTicket.assignedToId || ""
      );

      setOriginalAssignedTo(
        updatedTicket.assignedToId || ""
      );

      setEditForm({
        title: updatedTicket.title || "",
        description: updatedTicket.description || "",
        priority:
          updatedTicket.priority || "MEDIUM",
      });

      setEditMode(false);

      setActionMessage(
        "Ticket updated successfully."
      );

    } catch (err) {

      console.error(err);

      setActionMessage(
        err.response?.data?.message ||
        "Unable to update ticket."
      );

    } finally {

      setEditLoading(false);
    }
  };

  // =========================================================
  // SAVE MANAGEMENT CHANGES
  //
  // Status -> Support Agent/Admin
  // Priority -> Admin only in this section
  // Assignment -> Admin only
  // =========================================================

  const handleSaveManagement = async () => {

    try {

      setActionLoading(true);
      setActionMessage("");

      let updatedTicket = ticket;

      // -----------------------------------------------------
      // STATUS
      // -----------------------------------------------------

      if (status !== originalStatus) {

        const response = await axios.put(
          `http://localhost:8080/api/tickets/${id}/status?status=${status}`,
          {},
          {
            headers: {
              Authorization: `Bearer ${token}`,
            },
          }
        );

        updatedTicket = response.data;
      }

      // -----------------------------------------------------
      // PRIORITY
      //
      // Only Admin can change it here.
      // -----------------------------------------------------

      if (
        isAdmin &&
        priority !== originalPriority
      ) {

        const response = await axios.put(
          `http://localhost:8080/api/tickets/${id}/priority?priority=${priority}`,
          {},
          {
            headers: {
              Authorization: `Bearer ${token}`,
            },
          }
        );

        updatedTicket = response.data;
      }

      // -----------------------------------------------------
      // ASSIGNMENT
      //
      // ONLY ADMIN
      // -----------------------------------------------------

      if (
        isAdmin &&
        String(assignedTo) !==
          String(originalAssignedTo)
      ) {

        if (!assignedTo) {

          setActionMessage(
            "Please select a support agent."
          );

          setActionLoading(false);

          return;
        }

        const response = await axios.put(
          `http://localhost:8080/api/tickets/${id}/assign?userId=${assignedTo}`,
          {},
          {
            headers: {
              Authorization: `Bearer ${token}`,
            },
          }
        );

        updatedTicket = response.data;
      }

      // -----------------------------------------------------
      // UPDATE UI
      // -----------------------------------------------------

      setTicket(updatedTicket);

      setStatus(updatedTicket.status);
      setOriginalStatus(updatedTicket.status);

      setPriority(updatedTicket.priority);
      setOriginalPriority(updatedTicket.priority);

      setAssignedTo(
        updatedTicket.assignedToId || ""
      );

      setOriginalAssignedTo(
        updatedTicket.assignedToId || ""
      );

      setActionMessage(
        "Ticket changes saved successfully."
      );

    } catch (err) {

      console.error(err);

      setActionMessage(
        err.response?.data?.message ||
        "Unable to save ticket changes."
      );

    } finally {

      setActionLoading(false);
    }
  };

  // =========================================================
  // CLOSE TICKET
  //
  // Support Agent/Admin
  // Only after RESOLVED.
  // =========================================================

  const handleCloseTicket = async () => {

    try {

      setActionLoading(true);
      setActionMessage("");

      const response = await axios.put(
        `http://localhost:8080/api/tickets/${id}/close`,
        {},
        {
          headers: {
            Authorization: `Bearer ${token}`,
          },
        }
      );

      const updatedTicket = response.data;

      setTicket(updatedTicket);

      setStatus(updatedTicket.status);
      setOriginalStatus(updatedTicket.status);

      setActionMessage(
        "Ticket closed successfully."
      );

    } catch (err) {

      console.error(err);

      setActionMessage(
        err.response?.data?.message ||
        "Unable to close ticket."
      );

    } finally {

      setActionLoading(false);
    }
  };

  // =========================================================
  // ADD COMMENT
  // =========================================================

  const handleAddComment = async (event) => {

    event.preventDefault();

    if (!comment.trim()) {
      return;
    }

    try {

      setCommentLoading(true);
      setActionMessage("");

      await axios.post(
        `http://localhost:8080/api/tickets/${id}/comments`,
        {
          comment: comment.trim(),
        },
        {
          headers: {
            Authorization: `Bearer ${token}`,
          },
        }
      );

      setComment("");

      await loadComments();

      setActionMessage(
        "Comment added successfully."
      );

    } catch (err) {

      console.error(err);

      setActionMessage(
        err.response?.data?.message ||
        "Unable to add comment."
      );

    } finally {

      setCommentLoading(false);
    }
  };

  // =========================================================
  // LOADING
  // =========================================================

  if (loading) {

    return (
      <div className="ticket-details-state">

        <div className="ticket-details-loader"></div>

        <p>Loading ticket...</p>

      </div>
    );
  }

  // =========================================================
  // ERROR
  // =========================================================

  if (error || !ticket) {

    return (
      <div className="ticket-details-state">

        <div className="ticket-details-state-icon">
          !
        </div>

        <h3>
          Unable to load ticket
        </h3>

        <p>
          {error || "Ticket was not found."}
        </p>

        <button
          className="secondary-button"
          onClick={() => navigate("/tickets")}
        >
          Back to Tickets
        </button>

      </div>
    );
  }

  // =========================================================
  // MAIN UI
  // =========================================================

  return (
    <div className="ticket-details-page">

      {/* =====================================================
          HEADER
          ===================================================== */}

      <div className="ticket-details-header">

        <div>

          <button
            className="ticket-back-button"
            onClick={() => navigate("/tickets")}
          >
            ← Back to Tickets
          </button>

          <div className="ticket-details-title-row">

            <div>

              <div className="ticket-details-id">
                Ticket #{ticket.id}
              </div>

              <h1 className="page-title">
                {ticket.title}
              </h1>

              <p className="page-description">
                Service request details and activity.
              </p>

            </div>

          </div>

        </div>

        <div className="ticket-details-header-status">

          <span
            className={`ticket-status-badge ${
              ticket.status === "OPEN"
                ? "ticket-status-open"
                : ticket.status === "IN_PROGRESS"
                  ? "ticket-status-progress"
                  : ticket.status === "RESOLVED"
                    ? "ticket-status-resolved"
                    : "ticket-status-closed"
            }`}
          >
            {ticket.status.replace(
              "_",
              " "
            )}
          </span>

        </div>

      </div>

      {/* =====================================================
          ACTION MESSAGE
          ===================================================== */}

      {actionMessage && (
        <div className="ticket-action-message">
          {actionMessage}
        </div>
      )}

      {/* =====================================================
          MAIN GRID
          ===================================================== */}

      <div className="ticket-details-layout">

        {/* ===================================================
            LEFT SIDE
            =================================================== */}

        <div className="ticket-details-main">

          {/* =================================================
              DESCRIPTION / EMPLOYEE EDIT
              ================================================= */}

          <section className="ticket-details-card">

            <div className="ticket-details-card-heading">

              <div>

                <h2>
                  {editMode
                    ? "Edit Ticket"
                    : "Description"}
                </h2>

                <p>
                  {editMode
                    ? "Update the details of your service request."
                    : "Information provided with the service request."}
                </p>

              </div>

              {/* Employee edit button */}

              {canEdit && !editMode && (

                <button
                  type="button"
                  className="secondary-button"
                  onClick={handleStartEdit}
                >
                  ✎ Edit Ticket
                </button>

              )}

            </div>

            {!editMode ? (

              <div className="ticket-description">
                {ticket.description}
              </div>

            ) : (

              <form onSubmit={handleSaveEdit}>

                <div className="ticket-form-group">

                  <label htmlFor="edit-title">
                    Ticket title
                  </label>

                  <input
                    id="edit-title"
                    name="title"
                    type="text"
                    value={editForm.title}
                    onChange={handleEditChange}
                    disabled={editLoading}
                    required
                  />

                </div>

                <div className="ticket-form-group">

                  <label htmlFor="edit-description">
                    Description
                  </label>

                  <textarea
                    id="edit-description"
                    name="description"
                    value={editForm.description}
                    onChange={handleEditChange}
                    rows="7"
                    disabled={editLoading}
                    required
                  />

                </div>

                <div className="ticket-form-group">

                  <label htmlFor="edit-priority">
                    Priority
                  </label>

                  <select
                    id="edit-priority"
                    name="priority"
                    value={editForm.priority}
                    onChange={handleEditChange}
                    disabled={editLoading}
                  >

                    <option value="LOW">
                      Low
                    </option>

                    <option value="MEDIUM">
                      Medium
                    </option>

                    <option value="HIGH">
                      High
                    </option>

                    <option value="CRITICAL">
                      Critical
                    </option>

                  </select>

                </div>

                <div className="ticket-form-actions">

                  <button
                    type="button"
                    className="secondary-button"
                    onClick={handleCancelEdit}
                    disabled={editLoading}
                  >
                    Cancel
                  </button>

                  <button
                    type="submit"
                    className="primary-button"
                    disabled={editLoading}
                  >
                    {editLoading
                      ? "Saving..."
                      : "Save Changes"}
                  </button>

                </div>

              </form>

            )}

          </section>

          {/* =================================================
              COMMENTS
              ================================================= */}

          <section className="ticket-details-card">

            <div className="ticket-details-card-heading">

              <div>

                <h2>
                  Activity & Comments
                </h2>

                <p>
                  Communication related to this ticket.
                </p>

              </div>

              <span className="ticket-comment-count">
                {comments.length}
              </span>

            </div>

            <div className="ticket-comments">

              {comments.length === 0 ? (

                <div className="ticket-no-comments">
                  No comments yet.
                </div>

              ) : (

                comments.map((item) => (

                  <div
                    className="ticket-comment"
                    key={item.id}
                  >

                    <div className="ticket-comment-avatar">

                      {item.userName
                        ?.charAt(0)
                        ?.toUpperCase() || "U"}

                    </div>

                    <div className="ticket-comment-content">

                      <div className="ticket-comment-top">

                        <strong>
                          {item.userName}
                        </strong>

                        <span>
                          {item.userRole?.replace(
                            "_",
                            " "
                          )}
                        </span>

                        <time>
                          {formatDate(
                            item.createdAt
                          )}
                        </time>

                      </div>

                      <p>
                        {item.comment}
                      </p>

                    </div>

                  </div>

                ))

              )}

            </div>

            <form
              className="ticket-comment-form"
              onSubmit={handleAddComment}
            >

              <textarea
                placeholder="Write a comment..."
                value={comment}
                onChange={(event) =>
                  setComment(event.target.value)
                }
                rows="4"
              />

              <div className="ticket-comment-actions">

                <span>
                  Keep communication clear and
                  relevant to the service request.
                </span>

                <button
                  type="submit"
                  className="primary-button"
                  disabled={
                    commentLoading ||
                    !comment.trim()
                  }
                >
                  {commentLoading
                    ? "Posting..."
                    : "Add Comment"}
                </button>

              </div>

            </form>

          </section>

          <TicketHistory ticket={ticket} />

        </div>

        {/* ===================================================
            RIGHT SIDE
            =================================================== */}

        <aside className="ticket-details-side">

          {/* =================================================
              TICKET INFORMATION
              ================================================= */}

          <section className="ticket-details-card">

            <div className="ticket-details-card-heading">

              <div>

                <h2>
                  Ticket Information
                </h2>

                <p>
                  Current ticket state.
                </p>

              </div>

            </div>

            <div className="ticket-info-list">

              <div className="ticket-info-row">

                <span>Status</span>

                <strong>
                  {ticket.status.replace(
                    "_",
                    " "
                  )}
                </strong>

              </div>

              <div className="ticket-info-row">

                <span>Priority</span>

                <strong>
                  {ticket.priority}
                </strong>

              </div>

              <div className="ticket-info-row">

                <span>Created By</span>

                <strong>
                  {ticket.createdByName}
                </strong>

              </div>

              <div className="ticket-info-row">

                <span>Assigned To</span>

                <strong>
                  {ticket.assignedToName ||
                    "Unassigned"}
                </strong>

              </div>

              <div className="ticket-info-row">

                <span>Created</span>

                <strong>
                  {formatDate(
                    ticket.createdAt
                  )}
                </strong>

              </div>

              <div className="ticket-info-row">

                <span>Updated</span>

                <strong>
                  {formatDate(
                    ticket.updatedAt
                  )}
                </strong>

              </div>

            </div>

          </section>

          {/* =================================================
              MANAGEMENT
              ================================================= */}

          {canWork && (

            <section className="ticket-details-card">

              <div className="ticket-details-card-heading">

                <div>

                  <h2>
                    Manage Ticket
                  </h2>

                  <p>
                    Update service request workflow.
                  </p>

                </div>

              </div>

              <div className="ticket-management-form">

                {/* STATUS */}

                <label>
                  Status
                </label>

                <select
                  value={status}
                  disabled={actionLoading}
                  onChange={(event) =>
                    setStatus(
                      event.target.value
                    )
                  }
                >

                  <option value="OPEN">
                    Open
                  </option>

                  <option value="IN_PROGRESS">
                    In Progress
                  </option>

                  <option value="RESOLVED">
                    Resolved
                  </option>

                  {/* Admin can directly select Closed.
                      Support Agent uses Close Ticket button. */}

                  {isAdmin && (
                    <option value="CLOSED">
                      Closed
                    </option>
                  )}

                </select>

                {/* PRIORITY
                    ADMIN ONLY
                */}

                {isAdmin && (

                  <>
                    <label>
                      Priority
                    </label>

                    <select
                      value={priority}
                      disabled={actionLoading}
                      onChange={(event) =>
                        setPriority(
                          event.target.value
                        )
                      }
                    >

                      <option value="LOW">
                        Low
                      </option>

                      <option value="MEDIUM">
                        Medium
                      </option>

                      <option value="HIGH">
                        High
                      </option>

                      <option value="CRITICAL">
                        Critical
                      </option>

                    </select>
                  </>

                )}

                {/* ASSIGNMENT
                    ADMIN ONLY
                */}

                {canAssign && (

                  <>
                    <label>
                      Assign Support Agent
                    </label>

                    <select
                      value={assignedTo}
                      disabled={actionLoading}
                      onChange={(event) =>
                        setAssignedTo(
                          event.target.value
                        )
                      }
                    >

                      <option value="">
                        Unassigned
                      </option>

                      {agents.map((agent) => (

                        <option
                          key={agent.id}
                          value={agent.id}
                        >
                          {agent.name}
                        </option>

                      ))}

                    </select>
                  </>

                )}

                {/* SAVE MANAGEMENT */}

                <button
                  type="button"
                  className="primary-button"
                  disabled={actionLoading}
                  onClick={handleSaveManagement}
                >
                  {actionLoading
                    ? "Saving..."
                    : "Save Changes"}
                </button>

              </div>

            </section>

          )}

          {/* =================================================
              CLOSE TICKET
              SUPPORT AGENT / ADMIN
              ================================================= */}

          {canClose && (

            <section className="ticket-close-card">

              <div className="ticket-close-icon">
                ✓
              </div>

              <div>

                <h3>
                  Ticket resolved
                </h3>

                <p>
                  The service has been completed.
                  Close this ticket to finish the workflow.
                </p>

              </div>

              <button
                className="primary-button"
                disabled={actionLoading}
                onClick={handleCloseTicket}
              >
                {actionLoading
                  ? "Closing..."
                  : "Close Ticket"}
              </button>

            </section>

          )}

        </aside>

      </div>

    </div>
  );
}

export default TicketDetails;