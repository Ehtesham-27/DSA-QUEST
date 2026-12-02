import { Component, type ErrorInfo, type ReactNode } from 'react';
import { AlertCircle } from 'lucide-react';

interface Props {
  children: ReactNode;
  fallbackTitle?: string;
}

interface State {
  hasError: boolean;
  error?: Error;
}

export class ChartErrorBoundary extends Component<Props, State> {
  constructor(props: Props) {
    super(props);
    this.state = { hasError: false };
  }

  static getDerivedStateFromError(error: Error): State {
    return { hasError: true, error };
  }

  componentDidCatch(error: Error, errorInfo: ErrorInfo) {
    console.error('Chart rendering error:', error, errorInfo);
  }

  render() {
    if (this.state.hasError) {
      return (
        <div className="flex flex-col items-center justify-center py-8 text-center px-4">
          <AlertCircle size={24} className="text-amber-500 mb-2" />
          <p className="text-sm font-medium text-[#302E35]">
            {this.props.fallbackTitle || 'Unable to render chart'}
          </p>
          <p className="text-xs text-[#77727D] mt-1">
            Chart data temporarily unavailable.
          </p>
        </div>
      );
    }
    return this.props.children;
  }
}
