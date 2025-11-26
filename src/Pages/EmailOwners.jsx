import React, { useState, useEffect } from "react";

const BASE_URL = "http://localhost:8080/api/app";

const EmailOwners = () => {
  const [owners, setOwners] = useState([]);
  const [selectedOwners, setSelectedOwners] = useState([]); // ✅ NEW: Track selected owners
  const [loading, setLoading] = useState(false);
  const [notification, setNotification] = useState({ show: false, message: "", type: "" });
  const [emailResult, setEmailResult] = useState(null);
  const [showResultModal, setShowResultModal] = useState(false);

  const [form, setForm] = useState({
    subject: "",
    message: "",
    html: true,
  });

  const showNotification = (message, type = "success") => {
    setNotification({ show: true, message, type });
    setTimeout(() => {
      setNotification({ show: false, message: "", type: "" });
    }, 5000);
  };

  useEffect(() => {
    fetchOwners();
  }, []);

  const fetchOwners = async () => {
    try {
      const response = await fetch(`${BASE_URL}/getOwners`);
      const data = await response.json();
      
      if (Array.isArray(data)) {
        setOwners(data);
      } else if (data.owners && Array.isArray(data.owners)) {
        setOwners(data.owners);
      } else {
        setOwners([]);
      }
    } catch (error) {
      console.error("Error fetching owners:", error);
      setOwners([]);
    }
  };

  // ✅ NEW: Toggle individual owner selection
  const toggleOwnerSelection = (ownerId) => {
    setSelectedOwners(prev => {
      if (prev.includes(ownerId)) {
        return prev.filter(id => id !== ownerId);
      } else {
        return [...prev, ownerId];
      }
    });
  };

  // ✅ NEW: Select/Deselect all owners with email
  const toggleSelectAll = () => {
    const ownersWithEmail = owners.filter(o => o.owner_email && o.owner_email.trim() !== "");
    
    if (selectedOwners.length === ownersWithEmail.length) {
      // Deselect all
      setSelectedOwners([]);
    } else {
      // Select all owners with email
      setSelectedOwners(ownersWithEmail.map(o => o.owner_id));
    }
  };

  const handleSendEmail = async () => {
    // Validation
    if (!form.subject || form.subject.trim() === "") {
      showNotification("Please enter an email subject", "error");
      return;
    }

    if (!form.message || form.message.trim() === "") {
      showNotification("Please enter an email message", "error");
      return;
    }

    // ✅ UPDATED: Check if any owners are selected
    if (selectedOwners.length === 0) {
      showNotification("Please select at least one owner to send email to", "error");
      return;
    }

    const confirmed = window.confirm(
      `You are about to send an email to ${selectedOwners.length} selected pet owner(s). Continue?`
    );

    if (!confirmed) return;

    try {
      setLoading(true);

      // ✅ UPDATED: Send only to selected owners
      const selectedOwnerEmails = owners
        .filter(o => selectedOwners.includes(o.owner_id) && o.owner_email)
        .map(o => o.owner_email);

      const response = await fetch(`${BASE_URL}/sendBulkEmailToSelected`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          emails: selectedOwnerEmails, // ✅ Send selected emails
          subject: form.subject,
          message: form.message,
          html: form.html,
        }),
      });

      const data = await response.json();

      if (data.success) {
        setEmailResult(data);
        setShowResultModal(true);
        showNotification(
          `✅ Successfully sent ${data.successCount} out of ${selectedOwners.length} emails!`,
          "success"
        );
        
        // Reset form and selection
        setForm({
          subject: "",
          message: "",
          html: true,
        });
        setSelectedOwners([]); // ✅ Clear selection after sending
      } else {
        showNotification(data.message || "Failed to send emails", "error");
      }
    } catch (error) {
      console.error("Error sending emails:", error);
      showNotification("Failed to send emails. Please try again.", "error");
    } finally {
      setLoading(false);
    }
  };

  const handleTestEmail = async () => {
    const testEmail = prompt("Enter your email address to receive a test email:");
    
    if (!testEmail || testEmail.trim() === "") {
      return;
    }

    try {
      setLoading(true);

      const response = await fetch(`${BASE_URL}/sendTestEmail`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ email: testEmail }),
      });

      const data = await response.json();

      if (data.success) {
        showNotification(`✅ Test email sent to ${testEmail}`, "success");
      } else {
        showNotification(data.message || "Failed to send test email", "error");
      }
    } catch (error) {
      console.error("Error sending test email:", error);
      showNotification("Failed to send test email", "error");
    } finally {
      setLoading(false);
    }
  };

  const insertTemplate = (template) => {
    const templates = {
      appointment_reminder: {
        subject: "Upcoming Appointment Reminder",
        message: `<p>Dear Pet Owner,</p>
<p>This is a friendly reminder about your upcoming appointment at our pet care center.</p>
<p><strong>Important Information:</strong></p>
<ul>
  <li>Please arrive 10 minutes early</li>
  <li>Bring your pet's vaccination records</li>
  <li>Ensure your pet is well-rested</li>
</ul>
<p>If you need to reschedule, please contact us as soon as possible.</p>
<p>Best regards,<br>Pet Care Management Team</p>`,
      },
      vaccination_reminder: {
        subject: "Vaccination Due Reminder",
        message: `<p>Dear Pet Owner,</p>
<p>Our records indicate that your pet's vaccination may be due soon.</p>
<p><strong>Why Vaccination is Important:</strong></p>
<ul>
  <li>Protects your pet from serious diseases</li>
  <li>Prevents spread of illness to other animals</li>
  <li>Required for boarding and grooming services</li>
</ul>
<p>Please schedule an appointment at your earliest convenience.</p>
<p>Stay healthy,<br>Pet Care Management Team</p>`,
      },
      general_announcement: {
        subject: "Important Announcement from Pet Care",
        message: `<p>Dear Valued Pet Owner,</p>
<p>We have an important announcement to share with you.</p>
<p>[Your announcement content here]</p>
<p>Thank you for being part of our pet care family!</p>
<p>Warm regards,<br>Pet Care Management Team</p>`,
      },
      seasonal_checkup: {
        subject: "Seasonal Pet Health Checkup",
        message: `<p>Dear Pet Owner,</p>
<p>As the season changes, it's a great time to bring your pet in for a health checkup!</p>
<p><strong>Our Checkup Includes:</strong></p>
<ul>
  <li>Complete physical examination</li>
  <li>Weight and nutrition assessment</li>
  <li>Dental health check</li>
  <li>Vaccination status review</li>
</ul>
<p>Book your appointment today!</p>
<p>Best wishes,<br>Pet Care Management Team</p>`,
      },
    };

    const selected = templates[template];
    if (selected) {
      setForm({
        ...form,
        subject: selected.subject,
        message: selected.message,
      });
    }
  };

  const ownersWithEmail = owners.filter(o => o.owner_email && o.owner_email.trim() !== "");
  const ownersWithoutEmail = owners.length - ownersWithEmail.length;
  const allSelected = ownersWithEmail.length > 0 && selectedOwners.length === ownersWithEmail.length;

  return (
    <div className="main-content page-container">
      <style>{`
        @keyframes slideInRight {
          from {
            transform: translateX(100%);
            opacity: 0;
          }
          to {
            transform: translateX(0);
            opacity: 1;
          }
        }
        
        .notification-toast {
          position: fixed;
          top: 20px;
          right: 20px;
          min-width: 320px;
          max-width: 500px;
          padding: 16px 20px;
          border-radius: 12px;
          box-shadow: 0 10px 40px rgba(0, 0, 0, 0.2);
          z-index: 10000;
          animation: slideInRight 0.3s ease-out;
          display: flex;
          align-items: center;
          gap: 12px;
          font-weight: 600;
          font-size: 14px;
          line-height: 1.5;
        }
        
        .notification-toast.success {
          background: linear-gradient(135deg, #10b981, #059669);
          color: white;
        }
        
        .notification-toast.error {
          background: linear-gradient(135deg, #ef4444, #dc2626);
          color: white;
        }
        
        .email-card {
          background: white;
          border-radius: 16px;
          box-shadow: 0 4px 20px rgba(0,0,0,0.08);
          padding: 32px;
          max-width: 1200px;
          margin: 0 auto;
        }
        
        .stats-grid {
          display: grid;
          grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
          gap: 16px;
          margin-bottom: 32px;
        }
        
        .stat-card {
          background: linear-gradient(135deg, #667eea, #764ba2);
          color: white;
          padding: 20px;
          border-radius: 12px;
          text-align: center;
        }
        
        .stat-value {
          font-size: 32px;
          font-weight: 700;
          margin-bottom: 8px;
        }
        
        .stat-label {
          font-size: 14px;
          opacity: 0.9;
        }
        
        .template-selector {
          display: grid;
          grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
          gap: 12px;
          margin-bottom: 24px;
        }
        
        .template-btn {
          padding: 12px 16px;
          background: #f8fafc;
          border: 2px solid #e2e8f0;
          border-radius: 8px;
          cursor: pointer;
          transition: all 0.2s;
          font-weight: 600;
          font-size: 14px;
          text-align: left;
        }
        
        .template-btn:hover {
          border-color: #667eea;
          background: #eff6ff;
          transform: translateY(-2px);
        }
        
        .owner-list {
          max-height: 400px;
          overflow-y: auto;
          border: 2px solid #e2e8f0;
          border-radius: 12px;
          padding: 16px;
          margin-bottom: 24px;
          background: #f8fafc;
        }
        
        .owner-item {
          display: flex;
          align-items: center;
          gap: 12px;
          padding: 12px;
          background: white;
          border-radius: 8px;
          margin-bottom: 8px;
          cursor: pointer;
          transition: all 0.2s;
          border: 2px solid transparent;
        }
        
        .owner-item:hover {
          border-color: #667eea;
          transform: translateX(4px);
        }
        
        .owner-item.selected {
          border-color: #667eea;
          background: #eff6ff;
        }
        
        .owner-item.disabled {
          opacity: 0.5;
          cursor: not-allowed;
        }
        
        .owner-item.disabled:hover {
          border-color: transparent;
          transform: none;
        }
        
        .owner-checkbox {
          width: 20px;
          height: 20px;
          cursor: pointer;
        }
        
        .owner-info {
          flex: 1;
        }
        
        .owner-name {
          font-weight: 600;
          font-size: 14px;
          color: #1e293b;
        }
        
        .owner-email {
          font-size: 13px;
          color: #64748b;
        }
        
        .select-all-header {
          display: flex;
          align-items: center;
          gap: 12px;
          padding: 12px;
          background: #667eea;
          color: white;
          border-radius: 8px;
          margin-bottom: 12px;
          font-weight: 600;
          cursor: pointer;
        }
        
        .result-modal-overlay {
          position: fixed;
          top: 0;
          left: 0;
          right: 0;
          bottom: 0;
          background: rgba(0, 0, 0, 0.5);
          display: flex;
          align-items: center;
          justify-content: center;
          z-index: 9999;
        }
        
        .result-modal {
          background: white;
          border-radius: 16px;
          padding: 32px;
          max-width: 600px;
          width: 90%;
          max-height: 80vh;
          overflow-y: auto;
        }
        
        .result-summary {
          display: grid;
          grid-template-columns: repeat(3, 1fr);
          gap: 16px;
          margin-bottom: 24px;
        }
        
        .result-card {
          padding: 16px;
          border-radius: 8px;
          text-align: center;
        }
        
        .result-card.success {
          background: #d1fae5;
          color: #065f46;
        }
        
        .result-card.failed {
          background: #fee2e2;
          color: #991b1b;
        }
        
        .result-card.skipped {
          background: #fef3c7;
          color: #92400e;
        }
      `}</style>

      {notification.show && (
        <div className={`notification-toast ${notification.type}`}>
          <span style={{ fontSize: "24px" }}>
            {notification.type === "success" ? "✅" : "❌"}
          </span>
          <div>{notification.message}</div>
        </div>
      )}

      <h2 className="page-title">📧 Email Pet Owners</h2>

      <div className="email-card">
        {/* Stats */}
        <div className="stats-grid">
          <div className="stat-card">
            <div className="stat-value">{owners.length}</div>
            <div className="stat-label">Total Owners</div>
          </div>
          <div className="stat-card">
            <div className="stat-value">{ownersWithEmail.length}</div>
            <div className="stat-label">With Email</div>
          </div>
          <div className="stat-card" style={{background: selectedOwners.length > 0 ? "#10b981" : "#94a3b8"}}>
            <div className="stat-value">{selectedOwners.length}</div>
            <div className="stat-label">Selected</div>
          </div>
          {ownersWithoutEmail > 0 && (
            <div className="stat-card" style={{background: "#fbbf24"}}>
              <div className="stat-value">{ownersWithoutEmail}</div>
              <div className="stat-label">Without Email</div>
            </div>
          )}
        </div>

        {/* ✅ NEW: Owner Selection List */}
        <div style={{marginBottom: "32px"}}>
          <h3 style={{fontSize: "18px", fontWeight: "700", marginBottom: "16px"}}>
            👥 Select Recipients
          </h3>
          
          <div className="owner-list">
            {/* Select All */}
            <div className="select-all-header" onClick={toggleSelectAll}>
              <input
                type="checkbox"
                checked={allSelected}
                onChange={toggleSelectAll}
                className="owner-checkbox"
                style={{margin: 0}}
              />
              <span>
                {allSelected ? "✅ Deselect All" : "☑️ Select All"} ({ownersWithEmail.length} owners)
              </span>
            </div>

            {/* Owner List */}
            {owners.length === 0 ? (
              <div style={{textAlign: "center", padding: "32px", color: "#64748b"}}>
                No owners found
              </div>
            ) : (
              owners.map((owner) => {
                const hasEmail = owner.owner_email && owner.owner_email.trim() !== "";
                const isSelected = selectedOwners.includes(owner.owner_id);

                return (
                  <div
                    key={owner.owner_id}
                    className={`owner-item ${isSelected ? 'selected' : ''} ${!hasEmail ? 'disabled' : ''}`}
                    onClick={() => hasEmail && toggleOwnerSelection(owner.owner_id)}
                  >
                    <input
                      type="checkbox"
                      checked={isSelected}
                      onChange={() => hasEmail && toggleOwnerSelection(owner.owner_id)}
                      disabled={!hasEmail}
                      className="owner-checkbox"
                    />
                    <div className="owner-info">
                      <div className="owner-name">
                        {owner.owner_name || "Unnamed Owner"}
                      </div>
                      <div className="owner-email">
                        {hasEmail ? (
                          <>📧 {owner.owner_email}</>
                        ) : (
                          <span style={{color: "#ef4444"}}>❌ No email address</span>
                        )}
                      </div>
                    </div>
                    {isSelected && (
                      <span style={{fontSize: "20px"}}>✅</span>
                    )}
                  </div>
                );
              })
            )}
          </div>
        </div>

        {/* Email Templates */}
        <div style={{marginBottom: "24px"}}>
          <label style={{display: "block", marginBottom: "12px", fontWeight: "600", fontSize: "16px"}}>
            📝 Quick Templates
          </label>
          <div className="template-selector">
            <button
              className="template-btn"
              onClick={() => insertTemplate("appointment_reminder")}
            >
              📅 Appointment Reminder
            </button>
            <button
              className="template-btn"
              onClick={() => insertTemplate("vaccination_reminder")}
            >
              💉 Vaccination Reminder
            </button>
            <button
              className="template-btn"
              onClick={() => insertTemplate("general_announcement")}
            >
              📢 General Announcement
            </button>
            <button
              className="template-btn"
              onClick={() => insertTemplate("seasonal_checkup")}
            >
              🩺 Seasonal Checkup
            </button>
          </div>
        </div>

        {/* Subject */}
        <div style={{marginBottom: "24px"}}>
          <label style={{display: "block", marginBottom: "8px", fontWeight: "600", fontSize: "14px"}}>
            Subject <span style={{color: "#ef4444"}}>*</span>
          </label>
          <input
            type="text"
            className="form-input"
            placeholder="Enter email subject..."
            value={form.subject}
            onChange={(e) => setForm({ ...form, subject: e.target.value })}
            style={{width: "100%"}}
          />
        </div>

        {/* Message */}
        <div style={{marginBottom: "24px"}}>
          <label style={{display: "block", marginBottom: "8px", fontWeight: "600", fontSize: "14px"}}>
            Message <span style={{color: "#ef4444"}}>*</span>
          </label>
          <textarea
            className="form-textarea"
            placeholder="Enter your message here... (HTML supported)"
            value={form.message}
            onChange={(e) => setForm({ ...form, message: e.target.value })}
            rows="10"
            style={{width: "100%", fontFamily: "monospace"}}
          />
          <div style={{fontSize: "12px", color: "#64748b", marginTop: "4px"}}>
            💡 Tip: You can use HTML tags for formatting (e.g., &lt;strong&gt;, &lt;p&gt;, &lt;ul&gt;, &lt;li&gt;)
          </div>
        </div>

        {/* HTML Toggle */}
        <div style={{marginBottom: "24px"}}>
          <label style={{display: "flex", alignItems: "center", gap: "8px", cursor: "pointer"}}>
            <input
              type="checkbox"
              checked={form.html}
              onChange={(e) => setForm({ ...form, html: e.target.checked })}
            />
            <span style={{fontWeight: "600", fontSize: "14px"}}>
              Send as HTML (with styling)
            </span>
          </label>
        </div>

        {/* Buttons */}
        <div style={{display: "flex", gap: "12px", justifyContent: "space-between"}}>
          <button
            onClick={handleTestEmail}
            className="btn-cancel"
            disabled={loading}
            style={{flex: 1}}
          >
            📤 Send Test Email
          </button>
          <button
            onClick={handleSendEmail}
            className="btn-submit"
            disabled={loading || selectedOwners.length === 0}
            style={{flex: 2}}
          >
            {loading ? "⏳ Sending..." : `📧 Send to Selected (${selectedOwners.length})`}
          </button>
        </div>

        {selectedOwners.length === 0 && ownersWithEmail.length > 0 && (
          <div style={{
            marginTop: "16px",
            padding: "12px",
            background: "#fef3c7",
            border: "1px solid #fde68a",
            borderRadius: "8px",
            color: "#92400e",
            fontSize: "14px"
          }}>
            ⚠️ Please select at least one owner to send emails to.
          </div>
        )}

        {ownersWithEmail.length === 0 && (
          <div style={{
            marginTop: "16px",
            padding: "12px",
            background: "#fef2f2",
            border: "1px solid #fecaca",
            borderRadius: "8px",
            color: "#991b1b",
            fontSize: "14px"
          }}>
            ⚠️ No owners with email addresses found. Please add email addresses to owner records first.
          </div>
        )}
      </div>

      {/* Result Modal */}
      {showResultModal && emailResult && (
        <div className="result-modal-overlay" onClick={() => setShowResultModal(false)}>
          <div className="result-modal" onClick={(e) => e.stopPropagation()}>
            <h3 style={{marginBottom: "24px", fontSize: "24px", fontWeight: "700"}}>
              📊 Email Sending Results
            </h3>

            <div className="result-summary">
              <div className="result-card success">
                <div style={{fontSize: "32px", fontWeight: "700", marginBottom: "8px"}}>
                  {emailResult.successCount}
                </div>
                <div style={{fontSize: "14px", fontWeight: "600"}}>Sent Successfully</div>
              </div>
              <div className="result-card failed">
                <div style={{fontSize: "32px", fontWeight: "700", marginBottom: "8px"}}>
                  {emailResult.failedCount}
                </div>
                <div style={{fontSize: "14px", fontWeight: "600"}}>Failed</div>
              </div>
              <div className="result-card skipped">
                <div style={{fontSize: "32px", fontWeight: "700", marginBottom: "8px"}}>
                  {emailResult.skippedCount}
                </div>
                <div style={{fontSize: "14px", fontWeight: "600"}}>Skipped</div>
              </div>
            </div>

            {emailResult.successEmails && emailResult.successEmails.length > 0 && (
              <div style={{marginBottom: "16px"}}>
                <h4 style={{fontSize: "16px", fontWeight: "600", marginBottom: "8px", color: "#059669"}}>
                  ✅ Successfully Sent ({emailResult.successEmails.length})
                </h4>
                <div style={{
                  maxHeight: "150px",
                  overflowY: "auto",
                  background: "#f9fafb",
                  padding: "12px",
                  borderRadius: "8px",
                  fontSize: "13px"
                }}>
                  {emailResult.successEmails.map((email, index) => (
                    <div key={index}>{email}</div>
                  ))}
                </div>
              </div>
            )}

            {emailResult.failedEmails && emailResult.failedEmails.length > 0 && (
              <div style={{marginBottom: "16px"}}>
                <h4 style={{fontSize: "16px", fontWeight: "600", marginBottom: "8px", color: "#dc2626"}}>
                  ❌ Failed ({emailResult.failedEmails.length})
                </h4>
                <div style={{
                  maxHeight: "150px",
                  overflowY: "auto",
                  background: "#fef2f2",
                  padding: "12px",
                  borderRadius: "8px",
                  fontSize: "13px"
                }}>
                  {emailResult.failedEmails.map((item, index) => (
                    <div key={index}>
                      <strong>{item.email}</strong>: {item.reason}
                    </div>
                  ))}
                </div>
              </div>
            )}

            <button
              onClick={() => setShowResultModal(false)}
              className="btn-submit"
              style={{width: "100%", marginTop: "16px"}}
            >
              Close
            </button>
          </div>
        </div>
      )}
    </div>
  );
};

export default EmailOwners;