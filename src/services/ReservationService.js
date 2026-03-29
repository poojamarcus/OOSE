/**
 * ReservationService — Manages individual user booking history.
 */

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:3001/api';

class ReservationService {
  /**
   * Fetches all reservations for a specific passenger.
   * Join data from Flight, Seat, and Ticket tables.
   */
  async getMyReservations(passengerId) {
    if (!passengerId) return [];

    let mockBookings = [];
    try {
      const stored = localStorage.getItem('mockBookings');
      if (stored) {
        // Filter by passengerId, treating strings/numbers loosely
        mockBookings = JSON.parse(stored).filter(b => b.passenger_id == passengerId);
      }
    } catch (e) {
      console.error('Failed to parse mockBookings:', e);
    }

    try {
      const res = await fetch(`${API_BASE_URL}/reservations/${passengerId}`);
      
      const contentType = res.headers.get('content-type') || '';
      if (!contentType.includes('application/json')) {
        return mockBookings; // Return mocks silently if server sends HTML (Render cold start)
      }

      const result = await res.json();
      if (result.success) {
        return [...result.data, ...mockBookings];
      }
      return mockBookings;
    } catch (err) {
      console.error('ReservationService Error:', err);
      // Fallback gracefully without throwing so UI doesn't break
      return mockBookings;
    }
  }
}

export const reservationService = new ReservationService();
