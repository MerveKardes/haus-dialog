function Logo() {
  return (
    <span className="logo">
      <span className="logo-mark" aria-hidden="true">
        <svg
          width="22"
          height="22"
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          strokeWidth="1.9"
          strokeLinecap="round"
          strokeLinejoin="round"
        >
          <path d="M4 6a2 2 0 0 1 2-2h12a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2h-6l-4.5 3.5V17H6a2 2 0 0 1-2-2z" />
          <path d="M8.5 11 12 8l3.5 3" />
          <path d="M9.5 10.5V14h5v-3.5" />
        </svg>
      </span>
      <span className="logo-text">HausDialog</span>
    </span>
  )
}

export default Logo
