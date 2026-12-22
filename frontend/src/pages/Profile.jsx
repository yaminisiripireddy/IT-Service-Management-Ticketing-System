import { useState, useEffect } from "react";
import { useNavigate } from "react-router-dom";
import axios from "axios";
function Profile() {
  const navigate = useNavigate();
  const token = sessionStorage.getItem("token");
  const [otpTimeLeft, setOtpTimeLeft] = useState(300);
  const [resendingOtp, setResendingOtp] = useState(false);
  const [profile, setProfile] = useState(null);

  const [editMode, setEditMode] = useState(false);

  const [form, setForm] = useState({
    name: "",
    email: "",
    mobileNumber: "",
    role: "",
  });

  const [roleForm, setRoleForm] = useState({
    role: "",
    adminCode: "",
  });

  const [otp, setOtp] = useState("");

  const [showEmailOtp, setShowEmailOtp] = useState(false);
  const [showRoleChange, setShowRoleChange] = useState(false);

  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [verifying, setVerifying] = useState(false);
  const [changingRole, setChangingRole] = useState(false);

  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  // =========================================================
  // LOAD PROFILE
  // =========================================================

  const loadProfile = async () => {
    try {
      setLoading(true);
      setError("");

      const response = await axios.get(
        "http://localhost:8080/api/users/me",
        {
          headers: {
            Authorization: `Bearer ${token}`,
          },
        }
      );

      const data = response.data;

      setProfile(data);

      setForm({
        name: data.name || "",
        email: data.email || "",
        mobileNumber: data.mobileNumber || "",
        role: data.role || "EMPLOYEE",
      });

      sessionStorage.setItem("name", data.name || "");
      sessionStorage.setItem("email", data.email || "");
      sessionStorage.setItem("role", data.role || "EMPLOYEE");
      sessionStorage.setItem("userId", String(data.id));
    } catch (err) {
      console.error(err);

      if (err.response?.status === 401) {
        sessionStorage.clear();
        navigate("/login");
        return;
      }

      setError(
        err.response?.data?.message ||
          "Unable to load profile."
      );
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadProfile();
  }, []);
  useEffect(() => {
  if (!showEmailOtp || otpTimeLeft <= 0) {
    return;
  }

  const timerId = setTimeout(() => {
    setOtpTimeLeft((previous) => Math.max(0, previous - 1));
  }, 1000);

  return () => clearTimeout(timerId);
}, [showEmailOtp, otpTimeLeft]);

  // =========================================================
  // FORMAT ROLE
  // =========================================================

  const formatRole = (value) => {
    const currentRole = value || profile?.role;

    if (currentRole === "SUPPORT_AGENT") {
      return "Support Agent";
    }

    if (currentRole === "ADMIN") {
      return "Administrator";
    }

    return "Employee";
  };

  // =========================================================
  // INITIAL
  // =========================================================

  const getInitial = () => {
    if (!profile?.name) {
      return "U";
    }

    return profile.name.charAt(0).toUpperCase();
  };

  // =========================================================
  // FORM CHANGE
  // =========================================================

  const handleChange = (event) => {
    const { name, value } = event.target;

    setForm((previous) => ({
      ...previous,
      [name]: value,
    }));
  };

  // =========================================================
  // START EDIT
  // =========================================================

  const handleStartEdit = () => {
    setForm({
      name: profile?.name || "",
      email: profile?.email || "",
      mobileNumber: profile?.mobileNumber || "",
      role: profile?.role || "EMPLOYEE",
    });

    setMessage("");
    setError("");
    setEditMode(true);
  };

  // =========================================================
  // CANCEL EDIT
  // =========================================================

  const handleCancel = () => {
    setForm({
      name: profile?.name || "",
      email: profile?.email || "",
      mobileNumber: profile?.mobileNumber || "",
      role: profile?.role || "EMPLOYEE",
    });

    setMessage("");
    setError("");

    setShowEmailOtp(false);
    setShowRoleChange(false);

    setOtp("");

    setRoleForm({
      role: "",
      adminCode: "",
    });

    setEditMode(false);
  };

  // =========================================================
  // SAVE NAME / START EMAIL VERIFICATION
  // =========================================================

  const handleSubmit = async (event) => {
    event.preventDefault();

    setMessage("");
    setError("");

    const name = form.name.trim();
    const email = form.email.trim();

    if (!name) {
      setError("Name is required.");
      return;
    }

    if (!email) {
      setError("Email is required.");
      return;
    }

    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      setError("Please enter a valid email address.");
      return;
    }

    try {
      setSaving(true);

      const response = await axios.post(
        "http://localhost:8080/api/users/me/verification",
        {
          name,
          email,
          mobileNumber: form.mobileNumber.trim(),
        },
        {
          headers: {
            Authorization: `Bearer ${token}`,
          },
        }
      );

      const emailChanged =
        email.toLowerCase() !==
        profile.email.toLowerCase();

      if (emailChanged) {
        setShowEmailOtp(true);

        setMessage(
          response.data ||
            "Verification OTP sent to your new email address."
        );
      } else {
        await loadProfile();

        setEditMode(false);

        setMessage(
          response.data ||
            "Profile updated successfully."
        );
      }
  } catch (err) {
    console.error(err);

    const responseData = err.response?.data;

    const errorMessage =
      typeof responseData === "string"
        ? responseData
        : responseData?.message ||
          responseData?.detail ||
          responseData?.error ||
          "Unable to update profile.";

    setError(errorMessage);
  } finally {
    setSaving(false);
  }
  };

  // =========================================================
  // VERIFY EMAIL OTP
  // =========================================================

  const handleVerifyEmail = async () => {
    setMessage("");
    setError("");

    if (!otp.trim()) {
      setError("Please enter the OTP.");
      return;
    }

    try {
      setVerifying(true);

      await axios.post(
        "http://localhost:8080/api/users/me/verification/email",
        {
          otp: otp.trim(),
        },
        {
          headers: {
            Authorization: `Bearer ${token}`,
          },
        }
      );

      sessionStorage.clear();

      setShowEmailOtp(false);
      setOtp("");

      navigate("/login");
    } catch (err) {
      console.error(err);

              
        const responseData = err.response?.data;

        const errorMessage =
          typeof responseData === "string"
            ? responseData
            : responseData?.message ||
              responseData?.detail ||
              responseData?.error ||
              "Invalid or expired OTP.";

        setError(errorMessage);
    } finally {
      setVerifying(false);
    }
  };

  // =========================================================
  // OPEN ROLE CHANGE
  // =========================================================

  const handleOpenRoleChange = () => {
    setMessage("");
    setError("");

    setRoleForm({
      role: profile?.role || "EMPLOYEE",
      adminCode: "",
    });

    setShowRoleChange(true);
  };

  // =========================================================
  // CHANGE ROLE
  // =========================================================

  const handleRoleChange = async () => {
    setMessage("");
    setError("");

    const selectedRole = roleForm.role;

    if (!selectedRole) {
      setError("Please select a role.");
      return;
    }

    if (selectedRole === profile?.role) {
      setError("Please select a different role.");
      return;
    }

    // Admin code is required ONLY when changing to ADMIN
    if (
      selectedRole === "ADMIN" &&
      !roleForm.adminCode.trim()
    ) {
      setError(
        "Admin verification code is required when changing to Administrator."
      );
      return;
    }

    try {
      setChangingRole(true);

      const response = await axios.put(
        "http://localhost:8080/api/users/me/role",
        {
          role: selectedRole,
          adminCode:
            selectedRole === "ADMIN"
              ? roleForm.adminCode.trim()
              : "",
        },
        {
          headers: {
            Authorization: `Bearer ${token}`,
          },
        }
      );

      const updatedProfile = response.data;

      setProfile(updatedProfile);

      setForm((previous) => ({
        ...previous,
        role: updatedProfile.role,
      }));

      sessionStorage.setItem(
        "role",
        updatedProfile.role
      );

      setShowRoleChange(false);

      setRoleForm({
        role: "",
        adminCode: "",
      });

      setMessage(
        "Role changed successfully. Please login again to refresh your session."
      );

      // Logout and login again so the new role is loaded
      setTimeout(() => {
        sessionStorage.clear();
        navigate("/login");
      }, 1800);
    } catch (err) {
      console.error(err);

      const responseData = err.response?.data;
      const errorMessage =
        typeof responseData === "string"
          ? responseData
          : responseData?.message ||
            responseData?.detail ||
            responseData?.error ||
            "Unable to change role.";

      setError(errorMessage);
    } finally {
      setChangingRole(false);
    }
  };

  // =========================================================
  // CLOSE ROLE MODAL
  // =========================================================

  const handleCloseRoleModal = () => {
    if (changingRole) {
      return;
    }

    setShowRoleChange(false);

    setRoleForm({
      role: "",
      adminCode: "",
    });

    setError("");
  };

  // =========================================================
  // LOADING
  // =========================================================

  if (loading) {
    return (
      <div className="profile-page">
        <div className="profile-card">
          <p>Loading profile...</p>
        </div>
      </div>
    );
  }

  // =========================================================
  // LOAD ERROR
  // =========================================================

  if (error && !profile) {
    return (
      <div className="profile-page">
        <div className="profile-card">
          <h2>Unable to load profile</h2>

          <p>{error}</p>

          <button
            className="primary-button"
            onClick={loadProfile}
          >
            Try Again
          </button>
        </div>
      </div>
    );
  }

  // =========================================================
  // MAIN UI
  // =========================================================

  return (
    <div className="profile-page">

      {/* HEADER */}

      <div className="profile-page-header">
        <div>
          <h1>My Profile</h1>

          <p>
            Manage your account information and security settings.
          </p>
        </div>

        {!editMode && (
          <button
            className="primary-button"
            onClick={handleStartEdit}
          >
            ✎ Edit Profile
          </button>
        )}
      </div>

      {/* SUCCESS */}

      {message && (
        <div className="ticket-action-message">
          {message}
        </div>
      )}

      {/* ERROR */}

      {error && (
        <div className="ticket-action-message">
          {error}
        </div>
      )}

      <div className="profile-layout">

        {/* ===================================================
            MAIN PROFILE CARD
            =================================================== */}

        <div className="profile-card profile-main-card">

          <div className="profile-cover"></div>

          <div className="profile-main-content">

            <div className="profile-avatar">
              {getInitial()}
            </div>

            <div className="profile-identity">

              <h2>
                {profile?.name}
              </h2>

              <p>
                {profile?.email}
              </p>

              <span className="profile-role-badge">
                {formatRole()}
              </span>

            </div>
          </div>

          <div className="profile-divider"></div>

          {/* =================================================
              VIEW MODE
              ================================================= */}

          {!editMode ? (

            <div className="profile-information">

              <div className="profile-info-item">
                <span className="profile-info-label">
                  Full Name
                </span>

                <strong>
                  {profile?.name}
                </strong>
              </div>

              <div className="profile-info-item">
                <span className="profile-info-label">
                  Email Address
                </span>

                <strong>
                  {profile?.email}
                </strong>
              </div>

              <div className="profile-info-item">
                <span className="profile-info-label">
                  Mobile Number
                </span>

                <strong>
                  {profile?.mobileNumber ||
                    "Not available"}
                </strong>
              </div>

              <div className="profile-info-item">
                <span className="profile-info-label">
                  Account Role
                </span>

                <strong>
                  {formatRole()}
                </strong>
              </div>

              <div className="profile-info-item">
                <span className="profile-info-label">
                  User ID
                </span>

                <strong>
                  #{profile?.id}
                </strong>
              </div>

              <div className="profile-info-item">
                <span className="profile-info-label">
                  Member Since
                </span>

                <strong>
                  {profile?.createdAt
                    ? new Date(
                        profile.createdAt
                      ).toLocaleDateString()
                    : "—"}
                </strong>
              </div>

            </div>

          ) : (

            /* =================================================
               EDIT MODE
               ================================================= */

            <form
              className="profile-edit-form"
              onSubmit={handleSubmit}
            >

              {/* NAME */}

              <div className="ticket-form-group">

                <label htmlFor="profile-name">
                  Full Name
                </label>

                <input
                  id="profile-name"
                  name="name"
                  type="text"
                  value={form.name}
                  onChange={handleChange}
                  disabled={saving}
                  required
                />

              </div>

              {/* EMAIL */}

              <div className="ticket-form-group">

                <label htmlFor="profile-email">
                  Email Address
                </label>

                <input
                  id="profile-email"
                  name="email"
                  type="email"
                  value={form.email}
                  onChange={handleChange}
                  disabled={
                    saving || showEmailOtp
                  }
                  required
                />

                <small>
                  Changing your email requires OTP verification.
                </small>

              </div>

              {/* MOBILE */}

              <div className="ticket-form-group">

                <label htmlFor="profile-mobile">
                  Mobile Number
                </label>

                <input
                  id="profile-mobile"
                  name="mobileNumber"
                  type="text"
                  maxLength="10"
                  value={form.mobileNumber}
                  onChange={handleChange}
                  disabled={saving}
                  required
                />

                <small>
                  Mobile number can be changed directly.
                </small>

              </div>

              {/* ROLE */}

              <div className="ticket-form-group">

                <label>
                  Account Role
                </label>

                <div
                  style={{
                    display: "flex",
                    gap: "10px",
                    alignItems: "center",
                  }}
                >

                  <input
                    type="text"
                    value={formatRole()}
                    disabled
                  />

                  <button
                    type="button"
                    className="secondary-button"
                    onClick={handleOpenRoleChange}
                    disabled={saving}
                  >
                    Change Role
                  </button>

                </div>

                <small>
                  Administrator changes require an Admin verification code.
                </small>

              </div>

              {/* ACTIONS */}

              <div className="ticket-form-actions">

                <button
                  type="button"
                  className="secondary-button"
                  onClick={handleCancel}
                  disabled={saving}
                >
                  Cancel
                </button>

                <button
                  type="submit"
                  className="primary-button"
                  disabled={
                    saving || showEmailOtp
                  }
                >
                  {saving
                    ? "Saving..."
                    : "Save Changes"}
                </button>

              </div>

            </form>
          )}

        </div>

        {/* ===================================================
            RIGHT COLUMN
            =================================================== */}

        <div className="profile-side-column">

          {/* ACCOUNT STATUS */}

          <div className="profile-card profile-security-card">

            <div className="profile-card-heading">

              <div className="profile-card-icon">
                ✓
              </div>

              <div>

                <h3>
                  Account Status
                </h3>

                <p>
                  Your account is active.
                </p>

              </div>

            </div>

            <div className="profile-status">
              <span className="profile-status-dot"></span>
              Active
            </div>

          </div>

          {/* SECURITY */}

          <div className="profile-card">

            <div className="profile-card-heading">

              <div className="profile-card-icon">
                🔐
              </div>

              <div>

                <h3>
                  Security
                </h3>

                <p>
                  Your account security information
                </p>

              </div>

            </div>

            <div className="profile-information">

              <div className="profile-info-item">

                <span className="profile-info-label">
                  Email
                </span>

                <strong>
                  ✓ Verified
                </strong>

              </div>

              <div className="profile-info-item">

                <span className="profile-info-label">
                  Mobile
                </span>

                <strong>
                  ✓ Registered
                </strong>

              </div>

              <div className="profile-info-item">

                <span className="profile-info-label">
                  Password
                </span>

                <strong>
                  Managed securely
                </strong>

              </div>

            </div>

          </div>

          {/* HELP */}

          <div className="profile-card profile-help-card">

            <div className="profile-card-heading">

              <div className="profile-card-icon">
                ?
              </div>

              <div>

                <h3>
                  Need Help?
                </h3>

                <p>
                  Create a support ticket if you
                  need assistance.
                </p>

              </div>

            </div>

            <button
              className="profile-ticket-button"
              onClick={() =>
                navigate("/create-ticket")
              }
            >
              Create Support Ticket
            </button>

          </div>

        </div>

      </div>

     
      {/* EMAIL OTP MODAL */}

      {showEmailOtp && (
        <div
          style={{
            position: "fixed",
            inset: 0,
            background: "rgba(0,0,0,0.55)",
            display: "flex",
            alignItems: "center",
            justifyContent: "center",
            zIndex: 10000,
            padding: "16px",
            overflowY: "auto",
          }}
        >
          <div
            className="profile-card"
            style={{
              boxSizing: "border-box",
              width: "100%",
              maxWidth: "460px",
              minWidth: 0,
              maxHeight: "90vh",
              overflowY: "auto",
              overflowX: "hidden",
              padding: "24px",
              margin: "auto",
              background: "#ffffff",
              borderRadius: "16px",
              flexShrink: 1,
            }}
          >
            <h2 style={{ margin: "0 0 16px", lineHeight: 1.35 }}>
              Verify New Email
            </h2>

            <p style={{ lineHeight: 1.6, overflowWrap: "anywhere" }}>
              Enter the verification code sent to:
            </p>

            <strong
              style={{
                display: "block",
                overflowWrap: "anywhere",
                wordBreak: "break-word",
                marginBottom: "18px",
              }}
            >
              {form.email}
            </strong>

            <div className="ticket-form-group">
              <label htmlFor="profile-email-otp">Enter 6-digit OTP</label>

              <input
                id="profile-email-otp"
                type="text"
                inputMode="numeric"
                autoComplete="one-time-code"
                maxLength={6}
                value={otp}
                onChange={(event) =>
                  setOtp(
                    event.target.value.replace(/\D/g, "").slice(0, 6)
                  )
                }
                placeholder="Enter 6-digit OTP"
                disabled={verifying || otpTimeLeft === 0}
                style={{
                  boxSizing: "border-box",
                  width: "100%",
                  minWidth: 0,
                }}
              />
            </div>

            <p
              role="timer"
              aria-live="polite"
              style={{
                margin: "12px 0",
                fontSize: "14px",
                color: otpTimeLeft <= 30 ? "#c62828" : "#475569",
              }}
            >
              {otpTimeLeft > 0
                ? `OTP expires in ${String(
                    Math.floor(otpTimeLeft / 60)
                  ).padStart(2, "0")}:${String(
                    otpTimeLeft % 60
                  ).padStart(2, "0")}`
                : "OTP expired. Request a new code."}
            </p>

            <button
              type="button"
              className="secondary-button"
              disabled={resendingOtp || verifying}
              onClick={() =>
                handleResendEmailOtp()
              }
              style={{
                width: "100%",
                marginTop: "4px",
              }}
            >
              {resendingOtp ? "Sending OTP..." : "Resend OTP"}
            </button>

            <div
              className="ticket-form-actions"
              style={{
                display: "flex",
                justifyContent: "flex-end",
                flexWrap: "wrap",
                gap: "10px",
                marginTop: "20px",
              }}
            >
              <button
                type="button"
                className="secondary-button"
                onClick={() => {
                  setShowEmailOtp(false);
                  setOtp("");
                }}
                disabled={verifying || resendingOtp}
              >
                Cancel
              </button>

              <button
                type="button"
                className="primary-button"
                onClick={handleVerifyEmail}
                disabled={
                  verifying ||
                  resendingOtp ||
                  otpTimeLeft === 0 ||
                  otp.length !== 6
                }
              >
                {verifying ? "Verifying..." : "Verify Email"}
              </button>
            </div>
          </div>
        </div>
      )}

      {/* =====================================================
          ROLE CHANGE MODAL
          ===================================================== */}

      {showRoleChange && (

        <div className="role-modal-overlay">

          <div className="role-modal">

            {/* HEADER */}

            <div className="role-modal-header">

              <div>

                <h2>
                  Change Account Role
                </h2>

                <p>
                  Select the role you want to assign to your account.
                </p>

              </div>

              <button
                type="button"
                className="role-modal-close"
                onClick={handleCloseRoleModal}
                disabled={changingRole}
                aria-label="Close"
              >
                ×
              </button>

            </div>

            {/* CURRENT ROLE */}

            <div className="role-modal-field">

              <label htmlFor="current-profile-role">
                Current Role
              </label>

              <input
                id="current-profile-role"
                type="text"
                value={formatRole()}
                disabled
              />

            </div>

            {/* NEW ROLE */}

            <div className="role-modal-field">

              <label htmlFor="new-profile-role">
                New Role
              </label>

              <select
                id="new-profile-role"
                value={roleForm.role}
                onChange={(event) => {
                  const selectedRole =
                    event.target.value;

                  setRoleForm((previous) => ({
                    ...previous,
                    role: selectedRole,
                    adminCode:
                      selectedRole === "ADMIN"
                        ? previous.adminCode
                        : "",
                  }));

                  setError("");
                }}
                disabled={changingRole}
              >

                <option value="EMPLOYEE">
                  Employee
                </option>

                {profile?.role === "SUPPORT_AGENT" && (
                  <option value="SUPPORT_AGENT">Support Agent</option>
                )}

                <option value="ADMIN">
                  Administrator
                </option>

              </select>

            </div>

            {/* ADMIN CODE
                Shown ONLY when Administrator is selected */}

            {roleForm.role === "ADMIN" && (

              <div className="role-modal-field">

                <label htmlFor="admin-code">
                  Admin Verification Code
                </label>

                <input
                  id="admin-code"
                  type="password"
                  value={roleForm.adminCode}
                  onChange={(event) => {
                    setRoleForm((previous) => ({
                      ...previous,
                      adminCode:
                        event.target.value,
                    }));

                    setError("");
                  }}
                  placeholder="Enter Admin verification code"
                  disabled={changingRole}
                />

                <small>
                  An Admin verification code is required
                  to become an Administrator.
                </small>

              </div>
            )}

            {/* ROLE INFORMATION */}

            {roleForm.role !== "ADMIN" && (
              <div className="role-modal-info">
                <span>ⓘ</span>

                <p>
                  Admin verification is not required
                  for this role change.
                </p>
              </div>
            )}

            {/* ERROR */}

            {error && (

              <div className="role-modal-error">
                {error}
              </div>

            )}

            {/* ACTIONS */}

            <div className="role-modal-actions">

              <button
                type="button"
                className="role-modal-cancel"
                onClick={handleCloseRoleModal}
                disabled={changingRole}
              >
                Cancel
              </button>

              <button
                type="button"
                className="role-modal-submit"
                onClick={handleRoleChange}
                disabled={changingRole}
              >
                {changingRole
                  ? "Changing..."
                  : "Change Role"}
              </button>

            </div>

          </div>

        </div>
      )}

    </div>
  );
}

export default Profile;